package com.drivewise.domain;

import jakarta.persistence.*;

import java.time.LocalDateTime;

/** A PDF uploaded by an instructor. Its text is split into {@link DocumentChunk}s for the AI Study Assistant. */
@Entity
@Table(name = "study_documents")
public class StudyDocument {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 200)
    private String title;

    @Column(length = 500)
    private String description;

    @Column(name = "original_filename", nullable = false)
    private String originalFilename;

    /** Random file name on disk, never derived from user input. */
    @Column(name = "stored_filename", nullable = false, unique = true, length = 100)
    private String storedFilename;

    @Column(name = "size_bytes", nullable = false)
    private long sizeBytes;

    @Column(name = "page_count", nullable = false)
    private int pageCount;

    @Column(name = "chunk_count", nullable = false)
    private int chunkCount;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private DocumentStatus status = DocumentStatus.PROCESSING;

    @Column(name = "error_message", length = 500)
    private String errorMessage;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "uploaded_by")
    private User uploadedBy;

    @Column(name = "uploaded_at", nullable = false)
    private LocalDateTime uploadedAt;

    protected StudyDocument() {
    }

    public StudyDocument(String title, String description, String originalFilename, String storedFilename,
                         long sizeBytes, User uploadedBy, LocalDateTime uploadedAt) {
        this.title = title;
        this.description = description;
        this.originalFilename = originalFilename;
        this.storedFilename = storedFilename;
        this.sizeBytes = sizeBytes;
        this.uploadedBy = uploadedBy;
        this.uploadedAt = uploadedAt;
    }

    public void markReady(int pageCount, int chunkCount) {
        this.status = DocumentStatus.READY;
        this.pageCount = pageCount;
        this.chunkCount = chunkCount;
        this.errorMessage = null;
    }

    public void markFailed(int pageCount, String message) {
        this.status = DocumentStatus.FAILED;
        this.pageCount = pageCount;
        this.chunkCount = 0;
        this.errorMessage = message == null ? null : message.substring(0, Math.min(500, message.length()));
    }

    public boolean isReady() {
        return status == DocumentStatus.READY;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getTitle() { return title; }
    public String getDescription() { return description; }
    public String getOriginalFilename() { return originalFilename; }
    public String getStoredFilename() { return storedFilename; }
    public long getSizeBytes() { return sizeBytes; }
    public int getPageCount() { return pageCount; }
    public int getChunkCount() { return chunkCount; }
    public DocumentStatus getStatus() { return status; }
    public String getErrorMessage() { return errorMessage; }
    public User getUploadedBy() { return uploadedBy; }
    public LocalDateTime getUploadedAt() { return uploadedAt; }
}
