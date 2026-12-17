package com.drivewise.domain;

/** Nepal driving licence categories offered by the centre. */
public enum LicenseCategory {
    A("Category A", "Motorcycle, scooter, moped"),
    B("Category B", "Car, jeep, delivery van"),
    K("Category K", "Scooter, moped");

    private final String label;
    private final String vehicles;

    LicenseCategory(String label, String vehicles) {
        this.label = label;
        this.vehicles = vehicles;
    }

    public String getLabel() { return label; }
    public String getVehicles() { return vehicles; }
}
