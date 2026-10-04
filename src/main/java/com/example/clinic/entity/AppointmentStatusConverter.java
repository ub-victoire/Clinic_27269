package com.example.clinic.entity;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

import java.util.Locale;

@Converter
public class AppointmentStatusConverter implements AttributeConverter<AppointmentStatus, String> {

    @Override
    public String convertToDatabaseColumn(AppointmentStatus status) {
        return status == null ? null : status.name();
    }

    @Override
    public AppointmentStatus convertToEntityAttribute(String status) {
        return status == null ? null : AppointmentStatus.valueOf(status.trim().toUpperCase(Locale.ROOT));
    }
}