package com.drivewise.domain;

import jakarta.persistence.*;

import java.time.LocalDateTime;

/** A behind-the-wheel lesson for one enrolled student. */
@Entity
@Table(name = "practical_sessions")
public class PracticalSession {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "enrollment_id")
    private Enrollment enrollment;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "instructor_id")
    private User instructor;

    @Column(name = "start_time", nullable = false)
    private LocalDateTime startTime;

    @Column(name = "end_time", nullable = false)
    private LocalDateTime endTime;

    @Column(length = 80)
    private String vehicle;

    @Column(length = 150)
    private String location;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private SessionStatus status = SessionStatus.SCHEDULED;

    /** Instructor's score for the lesson, 0-10. */
    private Integer score;

    @Column(length = 1000)
    private String remarks;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    protected PracticalSession() {
    }

    public PracticalSession(Enrollment enrollment, User instructor, LocalDateTime startTime, LocalDateTime endTime,
                            String vehicle, String location, LocalDateTime createdAt) {
        this.enrollment = enrollment;
        this.instructor = instructor;
        this.startTime = startTime;
        this.endTime = endTime;
        this.vehicle = vehicle;
        this.location = location;
        this.createdAt = createdAt;
    }

    public void recordAttendance(boolean present, Integer score, String remarks) {
        this.status = present ? SessionStatus.COMPLETED : SessionStatus.ABSENT;
        this.score = present ? score : null;
        this.remarks = remarks;
    }

    public void cancel() {
        this.status = SessionStatus.CANCELLED;
    }

    public boolean hasStarted(LocalDateTime now) {
        return !now.isBefore(startTime);
    }

    public long getDurationMinutes() {
        return java.time.Duration.between(startTime, endTime).toMinutes();
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Enrollment getEnrollment() { return enrollment; }
    public User getInstructor() { return instructor; }
    public LocalDateTime getStartTime() { return startTime; }
    public LocalDateTime getEndTime() { return endTime; }
    public String getVehicle() { return vehicle; }
    public String getLocation() { return location; }
    public SessionStatus getStatus() { return status; }
    public Integer getScore() { return score; }
    public String getRemarks() { return remarks; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}
