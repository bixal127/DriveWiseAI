-- The original PDF of each study document is stored in the database, so it survives
-- hosts whose disk is reset on restart (e.g. containers). One row per document.
CREATE TABLE study_document_files (
    document_id BIGINT   NOT NULL PRIMARY KEY,
    content     LONGBLOB NOT NULL,
    CONSTRAINT fk_document_files_document FOREIGN KEY (document_id) REFERENCES study_documents (id) ON DELETE CASCADE
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;
