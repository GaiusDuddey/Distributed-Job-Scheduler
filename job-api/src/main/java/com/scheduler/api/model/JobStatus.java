package com.scheduler.api.model;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;

public enum JobStatus {
    PENDING,
    QUEUED,
    RUNNING,
    COMPLETED,
    FAILED,
    DEAD;

    @JsonValue
    public String toValue() {
        return name();
    }

    @JsonCreator
    public static JobStatus fromValue(String value) {
        return valueOf(value.toUpperCase());
    }
}
