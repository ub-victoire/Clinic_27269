package com.example.clinic.service;

import com.example.clinic.entity.Patient;
import com.example.clinic.repository.PatientRepository;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Component
public class PatientNameBackfill implements ApplicationRunner {

    private final PatientRepository patientRepository;

    public PatientNameBackfill(PatientRepository patientRepository) {
        this.patientRepository = patientRepository;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        List<Patient> legacyPatients = patientRepository.findAll().stream()
                .filter(patient -> patient.getFirstName() == null || patient.getLastName() == null)
                .toList();
        legacyPatients.forEach(patient -> patient.setFullName(patient.getFullName()));
        patientRepository.saveAll(legacyPatients);
    }
}