package com.drivewise.domain;

import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.LinkedHashSet;
import java.util.Set;

@Entity
@Table(name = "courses")
public class Course {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 120)
    private String name;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(name = "license_category", nullable = false, length = 5)
    private LicenseCategory licenseCategory;

    @Column(name = "duration_days", nullable = false)
    private int durationDays;

    /** How many practical driving sessions the course includes. */
    @Column(name = "practical_sessions", nullable = false)
    private int practicalSessions;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal fee;

    @Column(nullable = false)
    private boolean active = true;

    @ManyToMany
    @JoinTable(name = "course_instructors",
            joinColumns = @JoinColumn(name = "course_id"),
            inverseJoinColumns = @JoinColumn(name = "instructor_id"))
    @OrderBy("fullName")
    private Set<User> instructors = new LinkedHashSet<>();

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    protected Course() {
    }

    public Course(String name, String description, LicenseCategory licenseCategory, int durationDays,
                  int practicalSessions, BigDecimal fee) {
        this.name = name;
        this.description = description;
        this.licenseCategory = licenseCategory;
        this.durationDays = durationDays;
        this.practicalSessions = practicalSessions;
        this.fee = fee;
        this.createdAt = LocalDateTime.now();
    }

    public boolean isTaughtBy(User user) {
        return instructors.stream().anyMatch(i -> i.getId().equals(user.getId()));
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public LicenseCategory getLicenseCategory() { return licenseCategory; }
    public void setLicenseCategory(LicenseCategory licenseCategory) { this.licenseCategory = licenseCategory; }
    public int getDurationDays() { return durationDays; }
    public void setDurationDays(int durationDays) { this.durationDays = durationDays; }
    public int getPracticalSessions() { return practicalSessions; }
    public void setPracticalSessions(int practicalSessions) { this.practicalSessions = practicalSessions; }
    public BigDecimal getFee() { return fee; }
    public void setFee(BigDecimal fee) { this.fee = fee; }
    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
    public Set<User> getInstructors() { return instructors; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}
