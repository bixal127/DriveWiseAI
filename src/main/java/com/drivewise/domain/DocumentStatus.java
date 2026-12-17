package com.drivewise.domain;

public enum DocumentStatus {
    PROCESSING("Processing", "warning"),
    READY("Ready", "success"),
    FAILED("Failed", "danger");

    private final String label;
    private final String color;

    DocumentStatus(String label, String color) {
        this.label = label;
        this.color = color;
    }

    public String getLabel() { return label; }
    public String getColor() { return color; }
}
