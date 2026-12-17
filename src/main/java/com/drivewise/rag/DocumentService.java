package com.drivewise.rag;

import com.drivewise.domain.DocumentChunk;
import com.drivewise.domain.DocumentStatus;
import com.drivewise.domain.StudyDocument;
import com.drivewise.domain.User;
import com.drivewise.exception.BusinessException;
import com.drivewise.exception.NotFoundException;
import com.drivewise.repository.DocumentChunkRepository;
import com.drivewise.repository.StudyDocumentRepository;
import com.drivewise.util.AfterCommit;
import org.apache.pdfbox.pdmodel.encryption.InvalidPasswordException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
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
import java.util.UUID;

/**
 * Stores uploaded study PDFs and runs the ingestion pipeline:
 * extract text per page -> split into chunks -> embed each chunk -> save chunks -> add them to the search index.
 */
@Service
public class DocumentService {

    private static final Logger log = LoggerFactory.getLogger(DocumentService.class);

    private final StudyDocumentRepository documents;
    private final DocumentChunkRepository chunks;
    private final PdfTextExtractor extractor;
    private final TextChunker chunker;
    private final TextEmbedder embedder;
    private final VectorIndex index;
    private final Clock clock;
    private final Path storageDir;

    public DocumentService(StudyDocumentRepository documents, DocumentChunkRepository chunks, PdfTextExtractor extractor,
                           TextChunker chunker, TextEmbedder embedder, VectorIndex index, Clock clock,
                           @Value("${app.storage.dir:./data/uploads}") String storageDir) {
        this.documents = documents;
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
        String stored = UUID.randomUUID() + ".pdf";
        Path target = storageDir.resolve(stored);
        try (InputStream in = file.getInputStream()) {
            Files.copy(in, target, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            throw new BusinessException("The file could not be saved. Please try again.");
        }
        if (!looksLikePdf(target)) {
            deleteQuietly(target);
            throw new BusinessException("That file is not a valid PDF.");
        }
        return ingest(target, stored, original, file.getSize(), title, description, uploader);
    }

    /** Adds a PDF that is already on disk (used for the demo handbook). */
    @Transactional
    public StudyDocument importFile(Path source, String title, String description, User uploader) {
        String stored = UUID.randomUUID() + ".pdf";
        Path target = storageDir.resolve(stored);
        try {
            Files.copy(source, target, StandardCopyOption.REPLACE_EXISTING);
            return ingest(target, stored, source.getFileName().toString(), Files.size(target), title, description, uploader);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private StudyDocument ingest(Path file, String stored, String original, long size, String title,
                                 String description, User uploader) {
        AfterCommit.onRollback(() -> deleteQuietly(file)); // no orphan files if saving fails
        String cleanTitle = StringUtils.hasText(title) ? title.strip() : original.replaceAll("(?i)\\.pdf$", "");
        StudyDocument doc = documents.save(new StudyDocument(limit(cleanTitle, 200), limit(description, 500),
                limit(original, 255), stored, size, uploader, LocalDateTime.now(clock)));
        process(doc, file);
        return doc;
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
        Path file = fileFor(doc);
        documents.delete(doc);
        AfterCommit.run(() -> {
            index.removeDocument(id);
            deleteQuietly(file);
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

    public Path fileFor(StudyDocument doc) {
        Path path = storageDir.resolve(doc.getStoredFilename()).normalize();
        if (!path.startsWith(storageDir)) {
            throw new NotFoundException("Document not found");
        }
        return path;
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
