package com.example.clinic.service;

import com.example.clinic.entity.Doctor;
import com.example.clinic.repository.DoctorRepository;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Component
public class DoctorSchemaBackfill implements ApplicationRunner {

    private final DoctorRepository doctorRepository;
    private final JdbcTemplate jdbcTemplate;

    public DoctorSchemaBackfill(DoctorRepository doctorRepository, JdbcTemplate jdbcTemplate) {
        this.doctorRepository = doctorRepository;
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        Boolean officeIdNullable = jdbcTemplate.queryForObject(
            "SELECT is_nullable = 'YES' FROM information_schema.columns " +
                "WHERE table_schema = current_schema() AND table_name = 'doctor' AND column_name = 'office_id'",
            Boolean.class);
        if (Boolean.FALSE.equals(officeIdNullable)) {
            jdbcTemplate.execute("ALTER TABLE doctor ALTER COLUMN office_id DROP NOT NULL");
        }

        List<Doctor> legacyDoctors = doctorRepository.findAll().stream()
                .filter(doctor -> doctor.getFirstName() == null || doctor.getLastName() == null)
                .toList();
        legacyDoctors.forEach(doctor -> doctor.setFullName(doctor.getFullName()));
        doctorRepository.saveAll(legacyDoctors);
    }
}