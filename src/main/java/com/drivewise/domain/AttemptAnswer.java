package com.drivewise.domain;

import jakarta.persistence.*;

@Entity
@Table(name = "attempt_answers")
public class AttemptAnswer {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "attempt_id")
    private TestAttempt attempt;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "question_id")
    private Question question;

    /** A-D, or null when the question was left unanswered. */
    @Column(name = "selected_option", length = 1)
    private String selectedOption;

    @Column(nullable = false)
    private boolean correct;

    protected AttemptAnswer() {
    }

    public AttemptAnswer(TestAttempt attempt, Question question, String selectedOption) {
        this.attempt = attempt;
        this.question = question;
        this.selectedOption = selectedOption;
        this.correct = selectedOption != null && question.isCorrect(selectedOption);
    }

    public Long getId() { return id; }
    public TestAttempt getAttempt() { return attempt; }
    public Question getQuestion() { return question; }
    public String getSelectedOption() { return selectedOption; }
    public boolean isCorrect() { return correct; }
}
