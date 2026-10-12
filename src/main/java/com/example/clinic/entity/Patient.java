package com.example.clinic.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;

import java.util.ArrayList;
import java.util.List;

/**
 * Represents a patient in the clinic.
 * Maps to the PATIENT table from the ER diagram.
 */
@Entity
@Table(name = "patient")
public class Patient {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "patient_id")
    private Long patientId;

    @Column(name = "full_name", nullable = false)
    private String fullName;

    @Column(name = "first_name")
    private String firstName;

    @Column(name = "last_name")
    private String lastName;

    @Column(name = "ss_number")
    private String ssNumber;

    @JsonIgnore
    @OneToMany(mappedBy = "patient")
    private List<Appointment> appointments = new ArrayList<>();

    // ------------------------------------------------------------
    // Constructors
    // ------------------------------------------------------------

    public Patient() {
        // No-arg constructor is REQUIRED by JPA.
    }

    public Patient(String fullName) {
        setFullName(fullName);
    }

    // ------------------------------------------------------------
    // Getters and setters
    // ------------------------------------------------------------

    public Long getPatientId() {
        return patientId;
    }

    public void setPatientId(Long patientId) {
        this.patientId = patientId;
    }

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        this.fullName = fullName.trim().replaceAll("\\s+", " ");
        int lastSpace = this.fullName.lastIndexOf(' ');
        if (lastSpace < 0) {
            this.firstName = this.fullName;
            this.lastName = "";
        } else {
            this.firstName = this.fullName.substring(0, lastSpace);
            this.lastName = this.fullName.substring(lastSpace + 1);
        }
    }

    public String getFirstName() {
        return firstName;
    }

    public void setFirstName(String firstName) {
        this.firstName = firstName;
    }

    public String getLastName() {
        return lastName;
    }

    public String getSsNumber() {
        return ssNumber;
    }

    public void setSsNumber(String ssNumber) {
        this.ssNumber = ssNumber;
    }

    public void setLastName(String lastName) {
        this.lastName = lastName;
    }

    public void setNameParts(String firstName, String lastName) {
        this.firstName = firstName.trim().replaceAll("\\s+", " ");
        this.lastName = lastName.trim().replaceAll("\\s+", " ");
        this.fullName = this.firstName + " " + this.lastName;
    }

    public List<Appointment> getAppointments() {
    return appointments;
}

    public void setAppointments(List<Appointment> appointments) {
        this.appointments = appointments;
    }
}