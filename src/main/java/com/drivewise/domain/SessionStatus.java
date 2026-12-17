package com.drivewise.domain;

import java.util.EnumSet;
import java.util.Set;

public enum SessionStatus {
    SCHEDULED("Scheduled", "info"),
    COMPLETED("Completed", "success"),
    ABSENT("Absent", "danger"),
    CANCELLED("Cancelled", "secondary");

    /** Statuses that occupy the instructor's and student's time (used for clash detection). */
    public static final Set<SessionStatus> BOOKED = EnumSet.of(SCHEDULED, COMPLETED);

    private final String label;
    private final String color;

    SessionStatus(String label, String color) {
        this.label = label;
        this.color = color;
    }

    public String getLabel() { return label; }
    public String getColor() { return color; }
}
