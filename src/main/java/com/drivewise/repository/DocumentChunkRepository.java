package com.drivewise.repository;

import com.drivewise.domain.DocumentChunk;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface DocumentChunkRepository extends JpaRepository<DocumentChunk, Long> {

    /** Every chunk of every ready document: id, documentId, documentTitle, page, content, embedding. */
    @Query("""
            select c.id, d.id, d.title, c.pageNumber, c.content, c.embedding
            from DocumentChunk c join c.document d
            where d.status = com.drivewise.domain.DocumentStatus.READY""")
    List<Object[]> findAllForIndex();

    long count();
}
