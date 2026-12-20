package com.drivewise.domain;

/** How the AI Study Assistant produced an answer. */
public enum AnswerMode {
    /** A language model wrote the answer from the retrieved passages. */
    LLM("AI answer"),
    /** No language model configured or reachable: the best matching passage is shown. */
    EXTRACTIVE("Quoted from study material"),
    /** No passage passed the relevance threshold. */
    NOT_FOUND("Not found");

    private final String label;

    AnswerMode(String label) {
        this.label = label;
    }

    public String getLabel() { return label; }
}
