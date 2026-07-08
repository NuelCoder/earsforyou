package com.therapy.earsforyou.enums;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;

public enum ResourceType {
    HOTLINE ("HOTLINE"),
    WEBSITE ("WEBSITE"),
    CLINIC("CLINIC");


    private final String displayName;

    ResourceType (String displayName) {
        this.displayName = displayName;
    }

    @JsonValue
    public String getDisplayName() {
        return displayName;
    }

    @JsonCreator
    public static ResourceType fromValue(String value) {
        for (ResourceType resourceType : ResourceType.values()) {
            if (resourceType.displayName.equalsIgnoreCase(value)) {
                return resourceType;
            }
        }
        throw new IllegalArgumentException("Invalid role: " + value);
    }
}
