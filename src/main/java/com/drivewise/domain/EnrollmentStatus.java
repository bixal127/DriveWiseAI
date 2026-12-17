package com.drivewise.domain;

public enum EnrollmentStatus {
    ACTIVE("Active", "success"),
    COMPLETED("Completed", "primary"),
    CANCELLED("Cancelled", "secondary");

    private final String label;
    private final String color;

    EnrollmentStatus(String label, String color) {
        this.label = label;
        this.color = color;
    }

    public String getLabel() { return label; }
    public String getColor() { return color; }
}
