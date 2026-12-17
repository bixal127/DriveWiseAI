package com.drivewise.repository;

import com.drivewise.domain.DocumentStatus;
import com.drivewise.domain.StudyDocument;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface StudyDocumentRepository extends JpaRepository<StudyDocument, Long> {

    @Query("select d from StudyDocument d join fetch d.uploadedBy order by d.uploadedAt desc")
    List<StudyDocument> findAllDetailed();

    List<StudyDocument> findByStatusOrderByTitle(DocumentStatus status);

    long countByStatus(DocumentStatus status);
}
