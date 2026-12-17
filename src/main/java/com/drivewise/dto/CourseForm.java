package com.drivewise.dto;

import com.drivewise.domain.Course;
import com.drivewise.domain.LicenseCategory;
import com.drivewise.domain.User;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

public class CourseForm {

    @NotBlank(message = "Please enter a name")
    @Size(max = 120)
    private String name;

    @Size(max = 3000)
    private String description;

    @NotNull(message = "Please choose a licence category")
    private LicenseCategory licenseCategory;

    @NotNull(message = "Please enter the duration")
    @Min(value = 1, message = "At least 1 day")
    @Max(value = 365, message = "At most 365 days")
    private Integer durationDays = 30;

    @NotNull(message = "Please enter the number of practical sessions")
    @Min(value = 0, message = "Cannot be negative")
    @Max(value = 100, message = "At most 100")
    private Integer practicalSessions = 15;

    @NotNull(message = "Please enter the fee")
    @DecimalMin(value = "0", message = "Cannot be negative")
    private BigDecimal fee;

    private List<Long> instructorIds = new ArrayList<>();

    public static CourseForm from(Course c) {
        CourseForm f = new CourseForm();
        f.name = c.getName();
        f.description = c.getDescription();
        f.licenseCategory = c.getLicenseCategory();
        f.durationDays = c.getDurationDays();
        f.practicalSessions = c.getPracticalSessions();
        f.fee = c.getFee();
        f.instructorIds = new ArrayList<>(c.getInstructors().stream().map(User::getId).toList());
        return f;
    }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public LicenseCategory getLicenseCategory() { return licenseCategory; }
    public void setLicenseCategory(LicenseCategory licenseCategory) { this.licenseCategory = licenseCategory; }
    public Integer getDurationDays() { return durationDays; }
    public void setDurationDays(Integer durationDays) { this.durationDays = durationDays; }
    public Integer getPracticalSessions() { return practicalSessions; }
    public void setPracticalSessions(Integer practicalSessions) { this.practicalSessions = practicalSessions; }
    public BigDecimal getFee() { return fee; }
    public void setFee(BigDecimal fee) { this.fee = fee; }
    public List<Long> getInstructorIds() { return instructorIds; }
    public void setInstructorIds(List<Long> instructorIds) { this.instructorIds = instructorIds == null ? new ArrayList<>() : instructorIds; }
}
