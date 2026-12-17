package com.drivewise.domain;

import com.drivewise.dto.TopicScore;
import com.drivewise.service.AttemptService;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class TestScoringTest {

    private final User instructor = new User("teacher", "t@example.com", "Teacher", "x", Role.INSTRUCTOR);
    private final User student = new User("learner", "l@example.com", "Learner", "x", Role.STUDENT);

    private Question question(long id, String correct, Topic topic) {
        Question q = new Question("Question " + id, "a", "b", "c", "d", correct, null, topic, instructor);
        q.setId(id);
        return q;
    }

    private TestAttempt attemptWith(List<Question> questions, int passPercentage) {
        MockTest test = new MockTest("Mock", null, 10, passPercentage, instructor);
        test.replaceQuestions(questions);
        return new TestAttempt(test, student, LocalDateTime.of(2026, 1, 10, 9, 0));
    }

    @Test
    void scoresAndPasses() {
        Question q1 = question(1, "A", Topic.ROAD_SIGNS);
        Question q2 = question(2, "B", Topic.ROAD_SIGNS);
        Question q3 = question(3, "C", Topic.FIRST_AID);
        Question q4 = question(4, "D", Topic.FIRST_AID);
        TestAttempt attempt = attemptWith(List.of(q1, q2, q3, q4), 75);

        attempt.finish(List.of(
                new AttemptAnswer(attempt, q1, "A"),
                new AttemptAnswer(attempt, q2, "B"),
                new AttemptAnswer(attempt, q3, "C"),
                new AttemptAnswer(attempt, q4, "A")), LocalDateTime.of(2026, 1, 10, 9, 8));

        assertThat(attempt.getScore()).isEqualTo(3);
        assertThat(attempt.getTotal()).isEqualTo(4);
        assertThat(attempt.getPercentage()).isEqualByComparingTo(new BigDecimal("75.00"));
        assertThat(attempt.getPassed()).isTrue(); // exactly the pass mark passes
        assertThat(attempt.getStatus()).isEqualTo(AttemptStatus.SUBMITTED);
    }

    @Test
    void unansweredQuestionsCountAsWrong() {
        Question q1 = question(1, "A", Topic.TRAFFIC_RULES);
        Question q2 = question(2, "B", Topic.TRAFFIC_RULES);
        Question q3 = question(3, "C", Topic.TRAFFIC_RULES);
        TestAttempt attempt = attemptWith(List.of(q1, q2, q3), 60);

        attempt.finish(List.of(new AttemptAnswer(attempt, q1, "A"), new AttemptAnswer(attempt, q2, null),
                new AttemptAnswer(attempt, q3, null)), LocalDateTime.of(2026, 1, 10, 9, 5));

        assertThat(attempt.getPercentage()).isEqualByComparingTo(new BigDecimal("33.33"));
        assertThat(attempt.getPassed()).isFalse();
    }

    @Test
    void topicBreakdownFindsWeakTopics() {
        Question sign1 = question(1, "A", Topic.ROAD_SIGNS);
        Question sign2 = question(2, "A", Topic.ROAD_SIGNS);
        Question aid = question(3, "B", Topic.FIRST_AID);
        TestAttempt attempt = attemptWith(List.of(sign1, sign2, aid), 50);

        List<TopicScore> scores = AttemptService.topicBreakdown(List.of(
                new AttemptAnswer(attempt, sign1, "A"),
                new AttemptAnswer(attempt, sign2, "C"),
                new AttemptAnswer(attempt, aid, "B")));

        assertThat(scores).containsExactly(
                new TopicScore(Topic.ROAD_SIGNS, 1, 2),
                new TopicScore(Topic.FIRST_AID, 1, 1));
        assertThat(scores.getFirst().percent()).isEqualTo(50);
        assertThat(scores.get(1).percent()).isEqualTo(100);
    }
}
