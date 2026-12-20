package com.drivewise.rag;

import com.drivewise.domain.DocumentChunk;
import com.drivewise.domain.DocumentStatus;
import com.drivewise.domain.StudyDocument;
import com.drivewise.domain.StudyDocumentFile;
import com.drivewise.domain.User;
import com.drivewise.exception.BusinessException;
import com.drivewise.exception.NotFoundException;
import com.drivewise.repository.DocumentChunkRepository;
import com.drivewise.repository.StudyDocumentFileRepository;
import com.drivewise.repository.StudyDocumentRepository;
import com.drivewise.util.AfterCommit;
import org.apache.pdfbox.pdmodel.encryption.InvalidPasswordException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataAccessException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Stores uploaded study PDFs and runs the ingestion pipeline:
 * extract text per page -> split into chunks -> embed each chunk -> save chunks -> add them to the search index.
 * <p>
 * The original PDF is stored in the database ({@link StudyDocumentFile}), so it survives hosts whose disk is reset
 * on restart. Older versions kept files in {@code app.storage.dir}; those are still served from there and are
 * copied into the database on startup ({@link #storeMissingFiles()}).
 */
@Service
public class DocumentService {

    private static final Logger log = LoggerFactory.getLogger(DocumentService.class);

    private final StudyDocumentRepository documents;
    private final StudyDocumentFileRepository files;
    private final DocumentChunkRepository chunks;
    private final PdfTextExtractor extractor;
    private final TextChunker chunker;
    private final TextEmbedder embedder;
    private final VectorIndex index;
    private final Clock clock;
    private final Path storageDir;

    public DocumentService(StudyDocumentRepository documents, StudyDocumentFileRepository files,
                           DocumentChunkRepository chunks, PdfTextExtractor extractor,
                           TextChunker chunker, TextEmbedder embedder, VectorIndex index, Clock clock,
                           @Value("${app.storage.dir:./data/uploads}") String storageDir) {
        this.documents = documents;
        this.files = files;
        this.chunks = chunks;
        this.extractor = extractor;
        this.chunker = chunker;
        this.embedder = embedder;
        this.index = index;
        this.clock = clock;
        this.storageDir = Path.of(storageDir).toAbsolutePath().normalize();
        try {
            Files.createDirectories(this.storageDir);
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot create upload folder " + this.storageDir, e);
        }
    }

    @Transactional
    public StudyDocument upload(MultipartFile file, String title, String description, User uploader) {
        if (file == null || file.isEmpty()) {
            throw new BusinessException("Please choose a PDF file.");
        }
        String original = StringUtils.getFilename(StringUtils.cleanPath(
                file.getOriginalFilename() == null ? "document.pdf" : file.getOriginalFilename()));
        if (original == null || !original.toLowerCase().endsWith(".pdf")) {
            throw new BusinessException("Only PDF files can be uploaded.");
        }
        Path temp;
        try {
            temp = Files.createTempFile("drivewise-upload", ".pdf");
        } catch (IOException e) {
            throw new BusinessException("The file could not be saved. Please try again.");
        }
        try {
            try (InputStream in = file.getInputStream()) {
                Files.copy(in, temp, StandardCopyOption.REPLACE_EXISTING);
            } catch (IOException e) {
                throw new BusinessException("The file could not be saved. Please try again.");
            }
            if (!looksLikePdf(temp)) {
                throw new BusinessException("That file is not a valid PDF.");
            }
            return ingest(temp, original, title, description, uploader);
        } finally {
            deleteQuietly(temp);
        }
    }

    /** Adds a PDF that is already on disk (used for the demo handbook). The source file is left in place. */
    @Transactional
    public StudyDocument importFile(Path source, String title, String description, User uploader) {
        return ingest(source, source.getFileName().toString(), title, description, uploader);
    }

    private StudyDocument ingest(Path file, String original, String title, String description, User uploader) {
        byte[] content;
        try {
            content = Files.readAllBytes(file);
        } catch (IOException e) {
            throw new BusinessException("The file could not be read. Please try again.");
        }
        String cleanTitle = StringUtils.hasText(title) ? title.strip() : original.replaceAll("(?i)\\.pdf$", "");
        StudyDocument doc = documents.save(new StudyDocument(limit(cleanTitle, 200), limit(description, 500),
                limit(original, 255), UUID.randomUUID() + ".pdf", content.length, uploader, LocalDateTime.now(clock)));
        saveFile(doc.getId(), content);
        process(doc, file);
        return doc;
    }

    /** Stores the PDF bytes. A database that refuses the size is reported as a clear message. */
    private void saveFile(Long documentId, byte[] content) {
        try {
            files.saveAndFlush(new StudyDocumentFile(documentId, content));
        } catch (DataAccessException e) {
            log.error("Could not store the PDF for document {} ({} bytes)", documentId, content.length, e);
            throw new BusinessException("The database could not store this PDF. It may be larger than the "
                    + "database allows: try a smaller file, or ask the administrator to raise the limit.");
        }
    }

    private void process(StudyDocument doc, Path file) {
        long start = System.currentTimeMillis();
        List<PageText> pages;
        try {
            pages = extractor.extract(file);
        } catch (InvalidPasswordException e) {
            doc.markFailed(0, "The PDF is password-protected.");
            return;
        } catch (IOException e) {
            doc.markFailed(0, "The PDF could not be read: " + e.getMessage());
            return;
        }

        List<TextChunk> pieces = chunker.chunk(pages);
        if (pieces.isEmpty()) {
            doc.markFailed(pages.size(),
                    "No text was found. Scanned PDFs (images of pages) need OCR, which is not supported.");
            return;
        }

        List<float[]> vectors;
        try {
            vectors = embedder.embedAll(pieces.stream().map(TextChunk::text).toList());
        } catch (RuntimeException e) {
            log.error("Embedding failed for '{}'", doc.getTitle(), e);
            doc.markFailed(pages.size(), "The AI embedding model could not run on this computer: " + e.getMessage());
            return;
        }
        List<DocumentChunk> entities = new ArrayList<>();
        for (int i = 0; i < pieces.size(); i++) {
            TextChunk piece = pieces.get(i);
            entities.add(new DocumentChunk(doc, piece.page(), piece.index(), piece.text(),
                    VectorMath.toBytes(vectors.get(i))));
        }
        chunks.saveAll(entities);
        doc.markReady(pages.size(), pieces.size());

        List<IndexedChunk> indexed = new ArrayList<>();
        for (int i = 0; i < entities.size(); i++) {
            DocumentChunk c = entities.get(i);
            indexed.add(new IndexedChunk(c.getId(), doc.getId(), doc.getTitle(), c.getPageNumber(), c.getContent(),
                    vectors.get(i)));
        }
        long documentId = doc.getId();
        AfterCommit.run(() -> index.putDocument(documentId, indexed));
        log.info("Indexed '{}': {} pages, {} chunks in {} ms", doc.getTitle(), pages.size(), pieces.size(),
                System.currentTimeMillis() - start);
    }

    @Transactional
    public void delete(Long id) {
        StudyDocument doc = get(id);
        Path legacyFile = legacyFileFor(doc);
        files.findById(id).ifPresent(files::delete);
        documents.delete(doc);
        AfterCommit.run(() -> {
            index.removeDocument(id);
            if (legacyFile != null) {
                deleteQuietly(legacyFile);
            }
        });
    }

    public StudyDocument get(Long id) {
        return documents.findById(id).orElseThrow(() -> new NotFoundException("Document not found"));
    }

    public List<StudyDocument> listAll() {
        return documents.findAllDetailed();
    }

    public List<StudyDocument> listReady() {
        return documents.findByStatusOrderByTitle(DocumentStatus.READY);
    }

    /** The original PDF: from the database, or from the upload folder for documents saved by older versions. */
    @Transactional(readOnly = true)
    public Optional<byte[]> content(StudyDocument doc) {
        Optional<byte[]> stored = files.findById(doc.getId()).map(StudyDocumentFile::getContent);
        if (stored.isPresent()) {
            return stored;
        }
        Path legacy = legacyFileFor(doc);
        if (legacy != null && Files.isRegularFile(legacy)) {
            try {
                return Optional.of(Files.readAllBytes(legacy));
            } catch (IOException e) {
                log.warn("Could not read {}: {}", legacy, e.getMessage());
            }
        }
        return Optional.empty();
    }

    public boolean hasStoredFile(Long documentId) {
        return files.existsById(documentId);
    }

    /** Stores a PDF for a document that has none (used to restore the generated demo handbook). */
    @Transactional(propagation = Propagation.REQUIRES_NEW) // a failure here must not roll back the caller
    public void restoreFile(Long documentId, Path pdf) throws IOException {
        if (!files.existsById(documentId)) {
            saveFile(documentId, Files.readAllBytes(pdf));
        }
    }

    /** Copies PDFs that older versions kept on disk into the database. Returns how many were copied. */
    @Transactional
    public int storeMissingFiles() {
        int copied = 0;
        for (Long id : files.findDocumentIdsWithoutFile()) {
            Path legacy = documents.findById(id).map(this::legacyFileFor).orElse(null);
            if (legacy != null && Files.isRegularFile(legacy)) {
                try {
                    files.save(new StudyDocumentFile(id, Files.readAllBytes(legacy)));
                    copied++;
                } catch (IOException e) {
                    log.warn("Could not copy {} into the database: {}", legacy, e.getMessage());
                }
            }
        }
        return copied;
    }

    /** Where older versions stored the file on disk; null if the stored name would leave the upload folder. */
    private Path legacyFileFor(StudyDocument doc) {
        Path path = storageDir.resolve(doc.getStoredFilename()).normalize();
        return path.startsWith(storageDir) ? path : null;
    }

    /** Loads every ready chunk from the database into the in-memory index. */
    @Transactional(readOnly = true)
    public int reloadIndex() {
        List<IndexedChunk> all = new ArrayList<>();
        for (Object[] row : chunks.findAllForIndex()) {
            all.add(new IndexedChunk((Long) row[0], (Long) row[1], (String) row[2], (Integer) row[3], (String) row[4],
                    VectorMath.fromBytes((byte[]) row[5])));
        }
        index.replaceAll(all);
        return all.size();
    }

    private static boolean looksLikePdf(Path file) {
        try (InputStream in = Files.newInputStream(file)) {
            byte[] header = in.readNBytes(5);
            return new String(header, StandardCharsets.US_ASCII).equals("%PDF-");
        } catch (IOException e) {
            return false;
        }
    }

    private static void deleteQuietly(Path file) {
        try {
            Files.deleteIfExists(file);
        } catch (IOException e) {
            log.warn("Could not delete {}: {}", file, e.getMessage());
        }
    }

    private static String limit(String s, int max) {
        if (s == null || s.isBlank()) {
            return null;
        }
        String t = s.strip();
        return t.length() <= max ? t : t.substring(0, max);
    }
}
