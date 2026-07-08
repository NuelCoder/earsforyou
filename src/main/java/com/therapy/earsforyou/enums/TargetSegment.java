package com.therapy.earsforyou.enums;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;

public enum TargetSegment {
    ALL_USERS ("ALL_USERS"),
    RE_ENGAGEMENT ("RE_ENGAGEMENT"),
    SYSTEM_MAINTENANCE ("SYSTEM_MAINTENANCE");


    private final String displayName;

    TargetSegment(String displayName) {
        this.displayName = displayName;
    }

    @JsonValue
    public String getDisplayName() {
        return displayName;
    }

    @JsonCreator
    public static TargetSegment fromValue(String value) {
        for (TargetSegment targetSegment : TargetSegment.values()) {
            if (targetSegment.displayName.equalsIgnoreCase(value)) {
                return targetSegment;
            }
        }
        throw new IllegalArgumentException("Invalid role: " + value);
    }
}
