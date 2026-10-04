package com.example.clinic.dto;

import java.time.LocalDate;

public class PastPendingAppointmentDto {

    private final String patientName;
    private final String doctorName;
    private final LocalDate date;

    public PastPendingAppointmentDto(String patientName, String doctorName, LocalDate date) {
        this.patientName = patientName;
        this.doctorName = doctorName;
        this.date = date;
    }

    public String getPatientName() {
        return patientName;
    }

    public String getDoctorName() {
        return doctorName;
    }

    public LocalDate getDate() {
        return date;
    }
}