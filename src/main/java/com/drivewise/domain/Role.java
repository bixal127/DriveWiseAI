package com.drivewise.domain;

public enum Role {
    ADMIN("Administrator"),
    INSTRUCTOR("Instructor"),
    STUDENT("Student");

    private final String label;

    Role(String label) {
        this.label = label;
    }

    public String getLabel() { return label; }

    /** Instructors and administrators manage study material, questions, tests and practical sessions. */
    public boolean canTeach() {
        return this == ADMIN || this == INSTRUCTOR;
    }
}
