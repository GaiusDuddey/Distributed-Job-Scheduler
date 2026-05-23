package com.scheduler.api.model;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;

public enum JobPriority {
    LOW,
    NORMAL,
    HIGH,
    CRITICAL;

    @JsonValue
    public String toValue() {
        return name();
    }

    @JsonCreator
    public static JobPriority fromValue(String value) {
        return valueOf(value.toUpperCase());
    }
}
