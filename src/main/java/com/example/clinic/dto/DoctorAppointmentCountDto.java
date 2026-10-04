package com.example.clinic.dto;

public class DoctorAppointmentCountDto {

    private final Long doctorId;
    private final String doctorName;
    private final Long appointmentCount;

    public DoctorAppointmentCountDto(Long doctorId, String doctorName, Long appointmentCount) {
        this.doctorId = doctorId;
        this.doctorName = doctorName;
        this.appointmentCount = appointmentCount;
    }

    public Long getDoctorId() {
        return doctorId;
    }

    public String getDoctorName() {
        return doctorName;
    }

    public Long getAppointmentCount() {
        return appointmentCount;
    }
}