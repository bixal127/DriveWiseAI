package com.drivewise.repository;

import com.drivewise.domain.StudyDocumentFile;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface StudyDocumentFileRepository extends JpaRepository<StudyDocumentFile, Long> {

    /** Documents that have no stored PDF yet (uploaded before files were kept in the database). */
    @Query("select d.id from StudyDocument d where not exists "
            + "(select 1 from StudyDocumentFile f where f.documentId = d.id)")
    List<Long> findDocumentIdsWithoutFile();
}
