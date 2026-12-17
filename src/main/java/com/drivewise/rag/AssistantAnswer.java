package com.drivewise.rag;

import com.drivewise.domain.AnswerMode;

import java.util.List;

public record AssistantAnswer(String question, String answer, AnswerMode mode, List<SourceRef> sources,
                              Double topScore, long responseMs, String notice) {

    public boolean found() {
        return mode != AnswerMode.NOT_FOUND;
    }

    public AssistantAnswer withResponseMs(long millis) {
        return new AssistantAnswer(question, answer, mode, sources, topScore, millis, notice);
    }
}
