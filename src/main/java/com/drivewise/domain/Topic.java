package com.drivewise.domain;

/** Theory-exam topics used to group questions and build topic-wise reports. */
public enum Topic {
    ROAD_SIGNS("Road Signs", "bi-sign-stop"),
    TRAFFIC_RULES("Traffic Rules", "bi-signpost-split"),
    SAFE_DRIVING("Safe Driving", "bi-shield-check"),
    VEHICLE_MECHANICS("Vehicle & Mechanics", "bi-gear"),
    FIRST_AID("First Aid & Emergencies", "bi-bandaid"),
    ENVIRONMENT("Environment & Ethics", "bi-tree");

    private final String label;
    private final String icon;

    Topic(String label, String icon) {
        this.label = label;
        this.icon = icon;
    }

    public String getLabel() { return label; }
    public String getIcon() { return icon; }

    public String getCssClass() {
        return "topic-" + name().toLowerCase();
    }
}
