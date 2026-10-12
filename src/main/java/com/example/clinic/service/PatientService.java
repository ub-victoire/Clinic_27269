package com.example.clinic.service;

import com.example.clinic.dto.PatientRequest;
import com.example.clinic.entity.Patient;
import com.example.clinic.exception.ResourceNotFoundException;
import com.example.clinic.repository.PatientRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class PatientService {

    private final PatientRepository patientRepository;

    public PatientService(PatientRepository patientRepository) {
        this.patientRepository = patientRepository;
    }

    public List<Patient> getAll() {
        return patientRepository.findAll();
    }

    public List<Patient> getByLastName(String lastName) {
        return patientRepository.findByLastNameIgnoreCaseOrderByFirstNameAsc(lastName);
    }

    public List<Patient> getFrequent(long minAppointments) {
        if (minAppointments < 1) {
            throw new IllegalArgumentException("minAppointments must be 1 or greater.");
        }
        return patientRepository.findFrequentPatients(minAppointments);
    }

    public Patient getById(Long id) {
        return patientRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Patient not found with id: " + id));
    }

    public Patient create(PatientRequest request) {
        Patient patient = new Patient();
        applyName(patient, request);
        patient.setSsNumber(request.getSsNumber());
        if (patientRepository.existsByFullName(patient.getFullName())) {
            throw new IllegalArgumentException("Patient with full name '" + patient.getFullName() + "' already exists.");
        }

        return patientRepository.save(patient);
    }

    public Patient update(Long id, PatientRequest request) {
        Patient patient = getById(id);

        applyName(patient, request);
        if (request.getSsNumber() != null) {
            patient.setSsNumber(request.getSsNumber());
        }
        return patientRepository.save(patient);
    }

    private void applyName(Patient patient, PatientRequest request) {
        if (request == null) {
            throw new IllegalArgumentException("Patient name is required.");
        }

        String firstName = request.getFirstName();
        String lastName = request.getLastName();
        if (firstName != null || lastName != null) {
            if (firstName == null || firstName.isBlank() || lastName == null || lastName.isBlank()) {
                throw new IllegalArgumentException("Both firstName and lastName are required.");
            }
            patient.setNameParts(firstName, lastName);
            return;
        }

        if (request.getFullName() == null || request.getFullName().isBlank()) {
            throw new IllegalArgumentException("Patient fullName or both firstName and lastName are required.");
        }
        patient.setFullName(request.getFullName());
    }

    public void delete(Long id) {
        Patient patient = getById(id);
        patientRepository.delete(patient);
    }
}
