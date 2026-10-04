package com.example.clinic.dto;

public class BusiestOfficeDto {

    private final Long officeId;
    private final String roomNumber;
    private final Long appointmentCount;

    public BusiestOfficeDto(Long officeId, String roomNumber, Long appointmentCount) {
        this.officeId = officeId;
        this.roomNumber = roomNumber;
        this.appointmentCount = appointmentCount;
    }

    public Long getOfficeId() {
        return officeId;
    }

    public String getRoomNumber() {
        return roomNumber;
    }

    public Long getAppointmentCount() {
        return appointmentCount;
    }
}