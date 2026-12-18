package com.drivewise.domain;

import jakarta.persistence.*;

/** A small piece of a study document's text, with its page number and embedding vector. */
@Entity
@Table(name = "document_chunks")
public class DocumentChunk {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "document_id")
    private StudyDocument document;

    @Column(name = "page_number", nullable = false)
    private int pageNumber;

    @Column(name = "chunk_index", nullable = false)
    private int chunkIndex;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String content;

    /**
     * Unit-length float vector stored as little-endian bytes (see VectorMath).
     * Plain byte[] (no @Lob) maps to BLOB on MySQL and BYTEA on PostgreSQL.
     */
    @Column(nullable = false)
    private byte[] embedding;

    protected DocumentChunk() {
    }

    public DocumentChunk(StudyDocument document, int pageNumber, int chunkIndex, String content, byte[] embedding) {
        this.document = document;
        this.pageNumber = pageNumber;
        this.chunkIndex = chunkIndex;
        this.content = content;
        this.embedding = embedding;
    }

    public Long getId() { return id; }
    public StudyDocument getDocument() { return document; }
    public int getPageNumber() { return pageNumber; }
    public int getChunkIndex() { return chunkIndex; }
    public String getContent() { return content; }
    public byte[] getEmbedding() { return embedding; }
}
