package com.drivewise.service;

import com.drivewise.domain.AttemptAnswer;
import com.drivewise.domain.AttemptStatus;
import com.drivewise.domain.MockTest;
import com.drivewise.domain.Question;
import com.drivewise.domain.TestAttempt;
import com.drivewise.domain.Topic;
import com.drivewise.domain.User;
import com.drivewise.dto.TopicScore;
import com.drivewise.exception.BusinessException;
import com.drivewise.exception.NotFoundException;
import com.drivewise.repository.AttemptAnswerRepository;
import com.drivewise.repository.TestAttemptRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Taking mock tests: start, automatic scoring and topic-wise reports. */
@Service
public class AttemptService {

    /** Extra time allowed for the browser's automatic submission to arrive after the timer ends. */
    public static final Duration GRACE = Duration.ofSeconds(60);

    private final TestAttemptRepository attempts;
    private final AttemptAnswerRepository answers;
    private final MockTestService tests;
    private final Clock clock;

    public AttemptService(TestAttemptRepository attempts, AttemptAnswerRepository answers, MockTestService tests,
                          Clock clock) {
        this.attempts = attempts;
        this.answers = answers;
        this.tests = tests;
        this.clock = clock;
    }

    /** Starts a test, or resumes the student's unfinished attempt if its time has not run out. */
    @Transactional
    public TestAttempt start(Long testId, User student) {
        MockTest test = tests.get(testId);
        if (!test.isPublished()) {
            throw new BusinessException("This test is not available.");
        }
        if (test.getQuestions().isEmpty()) {
            throw new BusinessException("This test has no questions yet.");
        }
        LocalDateTime now = LocalDateTime.now(clock);
        Optional<TestAttempt> open = attempts.findFirstByStudentIdAndTestIdAndStatus(student.getId(), testId,
                AttemptStatus.IN_PROGRESS);
        if (open.isPresent()) {
            TestAttempt attempt = open.get();
            if (!isExpired(attempt, now)) {
                return attempt;
            }
            grade(attempt, Map.of(), now);
        }
        return attempts.save(new TestAttempt(test, student, now));
    }

    /** Loads a student's own attempt. An attempt whose time ran out is closed and scored as it stands. */
    @Transactional
    public TestAttempt openForStudent(Long attemptId, Long studentId) {
        TestAttempt attempt = attempts.findDetailedById(attemptId)
                .filter(a -> a.getStudent().getId().equals(studentId))
                .orElseThrow(() -> new NotFoundException("Test attempt not found"));
        LocalDateTime now = LocalDateTime.now(clock);
        if (!attempt.isSubmitted() && isExpired(attempt, now)) {
            grade(attempt, Map.of(), now);
        }
        return attempt;
    }

    /**
     * Scores the submitted answers. Answers that arrive after the deadline (plus a short grace period) are not
     * counted.
     */
    @Transactional
    public TestAttempt submit(Long attemptId, Long studentId, Map<Long, String> selected) {
        TestAttempt attempt = attempts.findDetailedById(attemptId)
                .filter(a -> a.getStudent().getId().equals(studentId))
                .orElseThrow(() -> new NotFoundException("Test attempt not found"));
        if (attempt.isSubmitted()) {
            throw new BusinessException("This test has already been submitted.");
        }
        LocalDateTime now = LocalDateTime.now(clock);
        grade(attempt, isExpired(attempt, now) ? Map.of() : selected, now);
        return attempt;
    }

    private void grade(TestAttempt attempt, Map<Long, String> selected, LocalDateTime now) {
        List<AttemptAnswer> graded = new ArrayList<>();
        for (Question q : attempt.getTest().getQuestions()) {
            String choice = selected.get(q.getId());
            // Unanswered questions have no choice (null); List.of(...).contains(null) would throw.
            boolean valid = choice != null && Question.OPTION_KEYS.contains(choice);
            graded.add(new AttemptAnswer(attempt, q, valid ? choice : null));
        }
        attempt.finish(graded, now);
    }

    private static boolean isExpired(TestAttempt attempt, LocalDateTime now) {
        return now.isAfter(attempt.getDeadline().plus(GRACE));
    }

    public long secondsLeft(TestAttempt attempt) {
        return Math.max(0, Duration.between(LocalDateTime.now(clock), attempt.getDeadline()).toSeconds());
    }

    /** Answers of an attempt keyed by question id. */
    public Map<Long, AttemptAnswer> answersByQuestion(Long attemptId) {
        Map<Long, AttemptAnswer> map = new HashMap<>();
        for (AttemptAnswer a : answers.findForAttempt(attemptId)) {
            map.put(a.getQuestion().getId(), a);
        }
        return map;
    }

    /** Topic-wise score for one attempt, in topic order. */
    public static List<TopicScore> topicBreakdown(Iterable<AttemptAnswer> list) {
        Map<Topic, long[]> totals = new EnumMap<>(Topic.class);
        for (AttemptAnswer a : list) {
            long[] t = totals.computeIfAbsent(a.getQuestion().getTopic(), k -> new long[2]);
            if (a.isCorrect()) {
                t[0]++;
            }
            t[1]++;
        }
        List<TopicScore> result = new ArrayList<>();
        totals.forEach((topic, t) -> result.add(new TopicScore(topic, t[0], t[1])));
        return result;
    }

    /** Topic-wise score across all of a student's submitted attempts. */
    public List<TopicScore> studentTopicStats(Long studentId) {
        return toTopicScores(answers.topicStats(studentId));
    }

    /** Topic-wise score across every student (shows the class's weak topics). */
    public List<TopicScore> classTopicStats() {
        return toTopicScores(answers.topicStats(null));
    }

    private static List<TopicScore> toTopicScores(List<Object[]> rows) {
        Map<Topic, TopicScore> map = new EnumMap<>(Topic.class);
        for (Object[] row : rows) {
            Topic topic = (Topic) row[0];
            map.put(topic, new TopicScore(topic, ((Number) row[1]).longValue(), ((Number) row[2]).longValue()));
        }
        return new ArrayList<>(map.values());
    }

    public List<TestAttempt> submittedForStudent(Long studentId) {
        return attempts.findSubmittedForStudent(studentId);
    }

    public List<TestAttempt> allSubmitted() {
        return attempts.findAllSubmitted();
    }

    /** Best percentage per test for a student. */
    public Map<Long, BigDecimal> bestByTest(Long studentId) {
        Map<Long, BigDecimal> result = new HashMap<>();
        for (Object[] row : attempts.bestByTestForStudent(studentId)) {
            result.put((Long) row[0], (BigDecimal) row[1]);
        }
        return result;
    }

    /** Per test: attempts, average %, pass rate %. */
    public Map<Long, TestStats> statsByTest() {
        Map<Long, TestStats> result = new HashMap<>();
        for (Object[] row : attempts.statsByTest()) {
            long count = (Long) row[1];
            double avg = row[2] == null ? 0 : ((Number) row[2]).doubleValue();
            long passes = row[3] == null ? 0 : ((Number) row[3]).longValue();
            result.put((Long) row[0], new TestStats(count, avg, count == 0 ? 0 : 100.0 * passes / count));
        }
        return result;
    }

    public record TestStats(long attempts, double averagePercent, double passRate) {
    }
}
