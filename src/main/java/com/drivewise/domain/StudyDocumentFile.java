package com.drivewise.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * The original PDF bytes of a {@link StudyDocument}. Kept in its own table so that listing documents
 * never loads the files.
 */
@Entity
@Table(name = "study_document_files")
public class StudyDocumentFile {

    @Id
    @Column(name = "document_id")
    private Long documentId;

    /** Plain byte[] (no @Lob) maps to LONGBLOB on MySQL and BYTEA on PostgreSQL. */
    @Column(nullable = false)
    private byte[] content;

    protected StudyDocumentFile() {
    }

    public StudyDocumentFile(Long documentId, byte[] content) {
        this.documentId = documentId;
        this.content = content;
    }

    public Long getDocumentId() { return documentId; }
    public byte[] getContent() { return content; }
}
