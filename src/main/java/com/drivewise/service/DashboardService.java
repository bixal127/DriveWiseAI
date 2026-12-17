package com.drivewise.service;

import com.drivewise.domain.AttemptStatus;
import com.drivewise.domain.DocumentStatus;
import com.drivewise.domain.EnrollmentStatus;
import com.drivewise.domain.Role;
import com.drivewise.domain.SessionStatus;
import com.drivewise.dto.AdminStats;
import com.drivewise.repository.AssistantQueryRepository;
import com.drivewise.repository.CourseRepository;
import com.drivewise.repository.DocumentChunkRepository;
import com.drivewise.repository.EnrollmentRepository;
import com.drivewise.repository.PracticalSessionRepository;
import com.drivewise.repository.QuestionRepository;
import com.drivewise.repository.StudyDocumentRepository;
import com.drivewise.repository.TestAttemptRepository;
import com.drivewise.repository.UserRepository;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class DashboardService {

    private final UserRepository users;
    private final CourseRepository courses;
    private final EnrollmentRepository enrollments;
    private final StudyDocumentRepository documents;
    private final DocumentChunkRepository chunks;
    private final QuestionRepository questions;
    private final TestAttemptRepository attempts;
    private final AssistantQueryRepository queries;
    private final PracticalSessionRepository sessions;
    private final AttemptService attemptService;

    public DashboardService(UserRepository users, CourseRepository courses, EnrollmentRepository enrollments,
                            StudyDocumentRepository documents, DocumentChunkRepository chunks,
                            QuestionRepository questions, TestAttemptRepository attempts,
                            AssistantQueryRepository queries, PracticalSessionRepository sessions,
                            AttemptService attemptService) {
        this.users = users;
        this.courses = courses;
        this.enrollments = enrollments;
        this.documents = documents;
        this.chunks = chunks;
        this.questions = questions;
        this.attempts = attempts;
        this.queries = queries;
        this.sessions = sessions;
        this.attemptService = attemptService;
    }

    public AdminStats adminStats() {
        Object[] overall = attempts.overallStats().getFirst();
        long submitted = ((Number) overall[0]).longValue();
        long passed = overall[1] == null ? 0 : ((Number) overall[1]).longValue();
        Double average = overall[2] == null ? null : ((Number) overall[2]).doubleValue();

        long asked = queries.count();
        Map<String, Long> byCourse = new LinkedHashMap<>();
        for (Object[] row : enrollments.countByCourse()) {
            byCourse.put((String) row[0], (Long) row[1]);
        }

        return new AdminStats(
                users.countByRole(Role.STUDENT),
                users.countByRole(Role.INSTRUCTOR),
                courses.findByActiveTrueOrderByName().size(),
                enrollments.countByStatus(EnrollmentStatus.ACTIVE),
                documents.countByStatus(DocumentStatus.READY),
                chunks.count(),
                questions.countByActiveTrue(),
                submitted,
                submitted == 0 ? null : 100.0 * passed / submitted,
                average,
                asked,
                asked == 0 ? null : 100.0 * queries.countByFoundFalse() / asked,
                queries.averageResponseMs(),
                sessions.countByStatus(SessionStatus.COMPLETED),
                sessions.countByStatus(SessionStatus.SCHEDULED),
                attemptService.classTopicStats(),
                byCourse);
    }

    public long submittedAttempts() {
        return attempts.countByStatus(AttemptStatus.SUBMITTED);
    }

    public List<com.drivewise.domain.AssistantQuery> recentQuestions() {
        return queries.findRecent();
    }
}
