package com.drivewise.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDateTime;

/** Scheduling a practical driving session. */
public class SessionForm {

    @NotNull(message = "Please choose a student")
    private Long enrollmentId;

    @NotNull(message = "Please choose a start time")
    @DateTimeFormat(pattern = "yyyy-MM-dd'T'HH:mm")
    private LocalDateTime startTime;

    @NotNull(message = "Please enter the length")
    @Min(value = 15, message = "At least 15 minutes")
    @Max(value = 240, message = "At most 4 hours")
    private Integer durationMinutes = 60;

    @Size(max = 80)
    private String vehicle;

    @Size(max = 150)
    private String location;

    public Long getEnrollmentId() { return enrollmentId; }
    public void setEnrollmentId(Long enrollmentId) { this.enrollmentId = enrollmentId; }
    public LocalDateTime getStartTime() { return startTime; }
    public void setStartTime(LocalDateTime startTime) { this.startTime = startTime; }
    public Integer getDurationMinutes() { return durationMinutes; }
    public void setDurationMinutes(Integer durationMinutes) { this.durationMinutes = durationMinutes; }
    public String getVehicle() { return vehicle; }
    public void setVehicle(String vehicle) { this.vehicle = vehicle; }
    public String getLocation() { return location; }
    public void setLocation(String location) { this.location = location; }
}
