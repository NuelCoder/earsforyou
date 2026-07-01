package com.therapy.earsforyou.enums;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;

public enum EmploymentStatus {
    STUDENT("Student"),
    EMPLOYED("Employed"),
    SELF_EMPLOYED("Self Employed"),
    UNEMPLOYED("Unemployed");

    private final String displayName;

    EmploymentStatus(String displayName) {
        this.displayName = displayName;
    }

    @JsonValue
    public String getDisplayName() {
        return displayName;
    }

    @JsonCreator
    public static EmploymentStatus fromValue(String value) {
        for (EmploymentStatus employmentStatus: EmploymentStatus.values()) {
            if (employmentStatus.displayName.equalsIgnoreCase(value)) {
                return employmentStatus;
            }
        }
        throw new IllegalArgumentException("Invalid role: " + value);
    }
}
