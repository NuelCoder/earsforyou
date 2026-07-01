package com.therapy.earsforyou.enums;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;

public enum Generation {
    GENERATION_BETA("Generation Beta"),
    GENERATION_ALPHA ("Generation Alpha"),
    GEN_Z("Gen-Z"),
    MILLENNIAL("Millennial"),
    GENERATION_X("Generation-X"),
    BABY_BOOMERS("Baby Boomers"),
    UNKNOWN("Unknown"),
    SILENT_GENERATION("Silent Generation");


    private final String displayName;

    Generation(String displayName) {
        this.displayName = displayName;
    }

    @JsonValue
    public String getDisplayName() {
        return displayName;
    }

    @JsonCreator
    public static Generation fromValue(String value) {
        for (Generation generation : Generation.values()) {
            if (generation.displayName.equalsIgnoreCase(value)) {
                return generation;
            }
        }
        throw new IllegalArgumentException("Invalid role: " + value);
    }
}
