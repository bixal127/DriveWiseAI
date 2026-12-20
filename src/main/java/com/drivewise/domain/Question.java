package com.drivewise.domain;

import jakarta.persistence.*;

import java.time.LocalDateTime;
import java.util.List;

/** A multiple-choice theory question written and verified by an instructor. */
@Entity
@Table(name = "questions")
public class Question {

    public static final List<String> OPTION_KEYS = List.of("A", "B", "C", "D");

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 500)
    private String text;

    @Column(name = "option_a", nullable = false, length = 250)
    private String optionA;

    @Column(name = "option_b", nullable = false, length = 250)
    private String optionB;

    @Column(name = "option_c", nullable = false, length = 250)
    private String optionC;

    @Column(name = "option_d", nullable = false, length = 250)
    private String optionD;

    @Column(name = "correct_option", nullable = false, length = 1)
    private String correctOption;

    @Column(length = 1000)
    private String explanation;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private Topic topic;

    @Column(nullable = false)
    private boolean active = true;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "created_by")
    private User createdBy;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    protected Question() {
    }

    public Question(String text, String optionA, String optionB, String optionC, String optionD,
                    String correctOption, String explanation, Topic topic, User createdBy) {
        update(text, optionA, optionB, optionC, optionD, correctOption, explanation, topic);
        this.createdBy = createdBy;
        this.createdAt = LocalDateTime.now();
    }

    public void update(String text, String optionA, String optionB, String optionC, String optionD,
                       String correctOption, String explanation, Topic topic) {
        if (correctOption == null || !OPTION_KEYS.contains(correctOption)) {
            throw new IllegalArgumentException("Correct option must be A, B, C or D");
        }
        this.text = text;
        this.optionA = optionA;
        this.optionB = optionB;
        this.optionC = optionC;
        this.optionD = optionD;
        this.correctOption = correctOption;
        this.explanation = explanation;
        this.topic = topic;
    }

    /** Option text for a key (A-D). */
    public String option(String key) {
        return switch (key) {
            case "A" -> optionA;
            case "B" -> optionB;
            case "C" -> optionC;
            case "D" -> optionD;
            default -> throw new IllegalArgumentException("Unknown option " + key);
        };
    }

    public boolean isCorrect(String selected) {
        return correctOption.equals(selected);
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getText() { return text; }
    public String getOptionA() { return optionA; }
    public String getOptionB() { return optionB; }
    public String getOptionC() { return optionC; }
    public String getOptionD() { return optionD; }
    public String getCorrectOption() { return correctOption; }
    public String getExplanation() { return explanation; }
    public Topic getTopic() { return topic; }
    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
    public User getCreatedBy() { return createdBy; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}
