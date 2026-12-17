package com.drivewise.service;

import com.drivewise.domain.MockTest;
import com.drivewise.domain.Question;
import com.drivewise.domain.User;
import com.drivewise.dto.MockTestForm;
import com.drivewise.exception.BusinessException;
import com.drivewise.exception.NotFoundException;
import com.drivewise.repository.MockTestRepository;
import com.drivewise.repository.QuestionRepository;
import com.drivewise.repository.TestAttemptRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class MockTestService {

    private final MockTestRepository tests;
    private final QuestionRepository questions;
    private final TestAttemptRepository attempts;

    public MockTestService(MockTestRepository tests, QuestionRepository questions, TestAttemptRepository attempts) {
        this.tests = tests;
        this.questions = questions;
        this.attempts = attempts;
    }

    public List<MockTest> listAll() {
        return tests.findAllNewestFirst();
    }

    public List<MockTest> listPublished() {
        return tests.findByPublishedTrueOrderByTitle();
    }

    public MockTest get(Long id) {
        return tests.findWithQuestionsById(id).orElseThrow(() -> new NotFoundException("Mock test not found"));
    }

    public Map<Long, Integer> questionCounts() {
        Map<Long, Integer> result = new HashMap<>();
        for (Object[] row : tests.questionCounts()) {
            result.put((Long) row[0], ((Number) row[1]).intValue());
        }
        return result;
    }

    public boolean hasAttempts(Long testId) {
        return attempts.existsByTestId(testId);
    }

    @Transactional
    public MockTest create(MockTestForm form, User author) {
        MockTest test = new MockTest(form.getTitle().trim(), blankToNull(form.getDescription()),
                form.getDurationMinutes(), form.getPassPercentage(), author);
        test.replaceQuestions(resolveQuestions(form.getQuestionIds()));
        return tests.save(test);
    }

    /** Questions cannot change once students have taken the test, so earlier results stay comparable. */
    @Transactional
    public MockTest update(Long id, MockTestForm form) {
        MockTest test = get(id);
        test.setTitle(form.getTitle().trim());
        test.setDescription(blankToNull(form.getDescription()));
        test.setDurationMinutes(form.getDurationMinutes());
        test.setPassPercentage(form.getPassPercentage());
        List<Long> current = test.getQuestions().stream().map(Question::getId).toList();
        if (!current.equals(form.getQuestionIds())) {
            if (attempts.existsByTestId(id)) {
                throw new BusinessException("Students have already taken this test, so its questions can't change. "
                        + "Create a new test instead.");
            }
            test.replaceQuestions(resolveQuestions(form.getQuestionIds()));
        }
        if (test.isPublished() && test.getQuestions().isEmpty()) {
            test.setPublished(false);
        }
        return test;
    }

    @Transactional
    public void setPublished(Long id, boolean published) {
        MockTest test = get(id);
        if (published && test.getQuestions().isEmpty()) {
            throw new BusinessException("Add at least one question before publishing.");
        }
        test.setPublished(published);
    }

    /** Keeps the order the instructor picked and ignores duplicates and inactive questions. */
    private List<Question> resolveQuestions(List<Long> ids) {
        List<Long> unique = new ArrayList<>(new LinkedHashSet<>(ids));
        Map<Long, Question> found = questions.findAllById(unique).stream()
                .filter(Question::isActive)
                .collect(Collectors.toMap(Question::getId, Function.identity()));
        return unique.stream().map(found::get).filter(q -> q != null).toList();
    }

    private static String blankToNull(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }
}
