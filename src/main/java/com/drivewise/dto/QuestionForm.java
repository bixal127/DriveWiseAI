package com.drivewise.dto;

import com.drivewise.domain.Question;
import com.drivewise.domain.Topic;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public class QuestionForm {

    @NotBlank(message = "Please enter the question")
    @Size(max = 500)
    private String text;

    @NotBlank(message = "Required") @Size(max = 250)
    private String optionA;
    @NotBlank(message = "Required") @Size(max = 250)
    private String optionB;
    @NotBlank(message = "Required") @Size(max = 250)
    private String optionC;
    @NotBlank(message = "Required") @Size(max = 250)
    private String optionD;

    @NotBlank(message = "Please choose the correct answer")
    @Pattern(regexp = "[ABCD]", message = "Choose A, B, C or D")
    private String correctOption;

    @Size(max = 1000)
    private String explanation;

    @NotNull(message = "Please choose a topic")
    private Topic topic;

    public static QuestionForm from(Question q) {
        QuestionForm f = new QuestionForm();
        f.text = q.getText();
        f.optionA = q.getOptionA();
        f.optionB = q.getOptionB();
        f.optionC = q.getOptionC();
        f.optionD = q.getOptionD();
        f.correctOption = q.getCorrectOption();
        f.explanation = q.getExplanation();
        f.topic = q.getTopic();
        return f;
    }

    public String getText() { return text; }
    public void setText(String text) { this.text = text; }
    public String getOptionA() { return optionA; }
    public void setOptionA(String optionA) { this.optionA = optionA; }
    public String getOptionB() { return optionB; }
    public void setOptionB(String optionB) { this.optionB = optionB; }
    public String getOptionC() { return optionC; }
    public void setOptionC(String optionC) { this.optionC = optionC; }
    public String getOptionD() { return optionD; }
    public void setOptionD(String optionD) { this.optionD = optionD; }
    public String getCorrectOption() { return correctOption; }
    public void setCorrectOption(String correctOption) { this.correctOption = correctOption; }
    public String getExplanation() { return explanation; }
    public void setExplanation(String explanation) { this.explanation = explanation; }
    public Topic getTopic() { return topic; }
    public void setTopic(Topic topic) { this.topic = topic; }
}
