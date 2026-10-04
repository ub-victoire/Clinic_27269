package com.example.clinic.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;

import java.util.ArrayList;
import java.util.List;

/**
 * Represents a doctor in the clinic.
 * Maps to the DOCTOR table from the ER diagram.
 *
 * A Doctor has exactly one Office.
 * The foreign key office_id lives in this (Doctor) table.
 */
@Entity
@Table(name = "doctor")
public class Doctor {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "doctor_id")
    private Long doctorId;

    @Column(name = "full_name", nullable = false)
    private String fullName;

    @Column(name = "first_name")
    private String firstName;

    @Column(name = "last_name")
    private String lastName;

    @OneToOne(optional = true)
    @JoinColumn(name = "office_id", nullable = true, unique = true)
    private Office office;

    @JsonIgnore
    @OneToMany(mappedBy = "doctor")
    private List<Appointment> appointments = new ArrayList<>();

        @JsonIgnore
        @ManyToMany
        @JoinTable(name = "doctor_specialization",
            joinColumns = @JoinColumn(name = "doctor_id", insertable = false, updatable = false),
            inverseJoinColumns = @JoinColumn(name = "specialization_id", insertable = false, updatable = false))
        private List<Specialization> specializations = new ArrayList<>();

    // ------------------------------------------------------------
    // Constructors
    // ------------------------------------------------------------

    public Doctor() {
        // Required by JPA.
    }

    public Doctor(String fullName, Office office) {
        setFullName(fullName);
        this.office = office;
    }

    // ------------------------------------------------------------
    // Getters and setters
    // ------------------------------------------------------------

    public Long getDoctorId() {
        return doctorId;
    }

    public void setDoctorId(Long doctorId) {
        this.doctorId = doctorId;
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

    public String getLastName() {
        return lastName;
    }

    public void setNameParts(String firstName, String lastName) {
        this.firstName = firstName.trim().replaceAll("\\s+", " ");
        this.lastName = lastName.trim().replaceAll("\\s+", " ");
        this.fullName = this.firstName + " " + this.lastName;
    }

    public Office getOffice() {
        return office;
    }

    public void setOffice(Office office) {
        this.office = office;
    }

    public List<Appointment> getAppointments() {
        return appointments;
    }

    public void setAppointments(List<Appointment> appointments) {
        this.appointments = appointments;
    }

    public List<Specialization> getSpecializations() {
        return specializations;
    }
}