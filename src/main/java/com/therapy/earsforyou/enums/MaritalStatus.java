package com.therapy.earsforyou.enums;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;

public enum MaritalStatus {
    SINGLE("Single"),
    DIVORCED("Divorced"),
    MARRIED("Married");

    private final String displayName;

    MaritalStatus(String displayName) {
        this.displayName = displayName;
    }

    @JsonValue
    public String getDisplayName() {
        return displayName;
    }

    @JsonCreator
    public static MaritalStatus fromValue(String value) {
        for (MaritalStatus maritalStatus: MaritalStatus.values()) {
            if (maritalStatus.displayName.equalsIgnoreCase(value)) {
                return maritalStatus;
            }
        }
        throw new IllegalArgumentException("Invalid role: " + value);
    }
}
