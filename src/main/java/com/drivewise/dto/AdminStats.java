package com.drivewise.dto;

import java.util.List;
import java.util.Map;

public record AdminStats(
        long students,
        long instructors,
        long activeCourses,
        long activeEnrollments,
        long readyDocuments,
        long chunks,
        long activeQuestions,
        long submittedAttempts,
        Double passRate,
        Double averageScore,
        long assistantQuestions,
        Double notFoundRate,
        Double averageAssistantMs,
        long completedSessions,
        long upcomingSessions,
        List<TopicScore> topicScores,
        Map<String, Long> enrollmentsByCourse) {
}
