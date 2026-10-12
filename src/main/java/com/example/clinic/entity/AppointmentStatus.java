package com.example.clinic.entity;

import com.fasterxml.jackson.annotation.JsonCreator;

import java.util.Locale;

public enum AppointmentStatus {
    SCHEDULED,
    CONFIRMED,
    PENDING,
    COMPLETED,
    CANCELLED;

    @JsonCreator
    public static AppointmentStatus fromJson(String value) {
        if (value == null) {
            return null;
        }
        return valueOf(value.trim().toUpperCase(Locale.ROOT));
    }
}