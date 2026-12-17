package com.drivewise.domain;

import jakarta.persistence.*;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "test_attempts")
public class TestAttempt {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "test_id")
    private MockTest test;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "student_id")
    private User student;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private AttemptStatus status = AttemptStatus.IN_PROGRESS;

    @Column(name = "started_at", nullable = false)
    private LocalDateTime startedAt;

    @Column(nullable = false)
    private LocalDateTime deadline;

    @Column(name = "submitted_at")
    private LocalDateTime submittedAt;

    @Column(nullable = false)
    private int total;

    private Integer score;

    @Column(precision = 5, scale = 2)
    private BigDecimal percentage;

    private Boolean passed;

    @OneToMany(mappedBy = "attempt", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<AttemptAnswer> answers = new ArrayList<>();

    protected TestAttempt() {
    }

    public TestAttempt(MockTest test, User student, LocalDateTime startedAt) {
        this.test = test;
        this.student = student;
        this.startedAt = startedAt;
        this.deadline = startedAt.plusMinutes(test.getDurationMinutes());
        this.total = test.getQuestions().size();
    }

    /** Stores the graded answers and the final score. */
    public void finish(List<AttemptAnswer> graded, LocalDateTime when) {
        answers.clear();
        answers.addAll(graded);
        int correct = (int) graded.stream().filter(AttemptAnswer::isCorrect).count();
        this.score = correct;
        this.percentage = total == 0 ? BigDecimal.ZERO
                : BigDecimal.valueOf(correct * 100L).divide(BigDecimal.valueOf(total), 2, RoundingMode.HALF_UP);
        this.passed = percentage.compareTo(BigDecimal.valueOf(test.getPassPercentage())) >= 0;
        this.status = AttemptStatus.SUBMITTED;
        this.submittedAt = when;
    }

    public boolean isSubmitted() {
        return status == AttemptStatus.SUBMITTED;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public MockTest getTest() { return test; }
    public User getStudent() { return student; }
    public AttemptStatus getStatus() { return status; }
    public LocalDateTime getStartedAt() { return startedAt; }
    public LocalDateTime getDeadline() { return deadline; }
    public LocalDateTime getSubmittedAt() { return submittedAt; }
    public int getTotal() { return total; }
    public Integer getScore() { return score; }
    public BigDecimal getPercentage() { return percentage; }
    public Boolean getPassed() { return passed; }
    public List<AttemptAnswer> getAnswers() { return answers; }
}
