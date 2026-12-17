package com.drivewise.domain;

import jakarta.persistence.*;

import java.time.LocalDateTime;

/** A question asked to the AI Study Assistant, kept for history and evaluation. */
@Entity
@Table(name = "assistant_queries")
public class AssistantQuery {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id")
    private User user;

    @Column(nullable = false, length = 1000)
    private String question;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String answer;

    @Column(nullable = false)
    private boolean found;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private AnswerMode mode;

    @Column(name = "top_score")
    private Double topScore;

    /** One source per line: documentId|page|title */
    @Column(length = 2000)
    private String sources;

    @Column(name = "response_ms", nullable = false)
    private int responseMs;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    protected AssistantQuery() {
    }

    public AssistantQuery(User user, String question, String answer, AnswerMode mode, Double topScore,
                          String sources, int responseMs, LocalDateTime createdAt) {
        this.user = user;
        this.question = question;
        this.answer = answer;
        this.mode = mode;
        this.found = mode != AnswerMode.NOT_FOUND;
        this.topScore = topScore;
        this.sources = sources;
        this.responseMs = responseMs;
        this.createdAt = createdAt;
    }

    public Long getId() { return id; }
    public User getUser() { return user; }
    public String getQuestion() { return question; }
    public String getAnswer() { return answer; }
    public boolean isFound() { return found; }
    public AnswerMode getMode() { return mode; }
    public Double getTopScore() { return topScore; }
    public String getSources() { return sources; }
    public int getResponseMs() { return responseMs; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}
