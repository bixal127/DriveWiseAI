package com.drivewise.dto;

import com.drivewise.domain.MockTest;
import com.drivewise.domain.Question;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.ArrayList;
import java.util.List;

public class MockTestForm {

    @NotBlank(message = "Please enter a title")
    @Size(max = 150)
    private String title;

    @Size(max = 500)
    private String description;

    @NotNull(message = "Please enter the time limit")
    @Min(value = 1, message = "At least 1 minute")
    @Max(value = 180, message = "At most 180 minutes")
    private Integer durationMinutes = 20;

    @NotNull(message = "Please enter the pass mark")
    @Min(value = 1, message = "Between 1 and 100")
    @Max(value = 100, message = "Between 1 and 100")
    private Integer passPercentage = 50;

    private List<Long> questionIds = new ArrayList<>();

    public static MockTestForm from(MockTest t) {
        MockTestForm f = new MockTestForm();
        f.title = t.getTitle();
        f.description = t.getDescription();
        f.durationMinutes = t.getDurationMinutes();
        f.passPercentage = t.getPassPercentage();
        f.questionIds = new ArrayList<>(t.getQuestions().stream().map(Question::getId).toList());
        return f;
    }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public Integer getDurationMinutes() { return durationMinutes; }
    public void setDurationMinutes(Integer durationMinutes) { this.durationMinutes = durationMinutes; }
    public Integer getPassPercentage() { return passPercentage; }
    public void setPassPercentage(Integer passPercentage) { this.passPercentage = passPercentage; }
    public List<Long> getQuestionIds() { return questionIds; }
    public void setQuestionIds(List<Long> questionIds) { this.questionIds = questionIds == null ? new ArrayList<>() : questionIds; }
}
