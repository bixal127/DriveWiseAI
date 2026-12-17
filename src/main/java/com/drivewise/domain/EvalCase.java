package com.drivewise.domain;

import jakarta.persistence.*;

import java.time.LocalDateTime;

/**
 * One test question for the retrieval evaluation. If {@code expectedDocument} is null the question is
 * outside the study material and the assistant is expected to answer "not found".
 */
@Entity
@Table(name = "eval_cases")
public class EvalCase {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 500)
    private String question;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "expected_document_id")
    private StudyDocument expectedDocument;

    @Column(name = "expected_page")
    private Integer expectedPage;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    protected EvalCase() {
    }

    public EvalCase(String question, StudyDocument expectedDocument, Integer expectedPage, LocalDateTime createdAt) {
        this.question = question;
        this.expectedDocument = expectedDocument;
        this.expectedPage = expectedPage;
        this.createdAt = createdAt;
    }

    public boolean expectsAnswer() {
        return expectedDocument != null;
    }

    public Long getId() { return id; }
    public String getQuestion() { return question; }
    public StudyDocument getExpectedDocument() { return expectedDocument; }
    public Integer getExpectedPage() { return expectedPage; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}
