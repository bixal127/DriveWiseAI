package com.drivewise.service;

import com.drivewise.domain.Question;
import com.drivewise.domain.Topic;
import com.drivewise.domain.User;
import com.drivewise.dto.QuestionForm;
import com.drivewise.exception.NotFoundException;
import com.drivewise.repository.QuestionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/** The instructor-managed question bank. Questions are deactivated rather than deleted so past results stay valid. */
@Service
public class QuestionService {

    private final QuestionRepository questions;

    public QuestionService(QuestionRepository questions) {
        this.questions = questions;
    }

    public List<Question> search(Topic topic) {
        return questions.search(topic);
    }

    public List<Question> active() {
        return questions.findByActiveTrueOrderByTopicAscIdAsc();
    }

    public Question get(Long id) {
        return questions.findById(id).orElseThrow(() -> new NotFoundException("Question not found"));
    }

    @Transactional
    public Question create(QuestionForm f, User author) {
        return questions.save(new Question(f.getText().trim(), f.getOptionA().trim(), f.getOptionB().trim(),
                f.getOptionC().trim(), f.getOptionD().trim(), f.getCorrectOption(), blankToNull(f.getExplanation()),
                f.getTopic(), author));
    }

    @Transactional
    public Question update(Long id, QuestionForm f) {
        Question q = get(id);
        q.update(f.getText().trim(), f.getOptionA().trim(), f.getOptionB().trim(), f.getOptionC().trim(),
                f.getOptionD().trim(), f.getCorrectOption(), blankToNull(f.getExplanation()), f.getTopic());
        return q;
    }

    @Transactional
    public void setActive(Long id, boolean active) {
        get(id).setActive(active);
    }

    private static String blankToNull(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }
}
