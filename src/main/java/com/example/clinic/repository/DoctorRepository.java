package com.example.clinic.repository;

import com.example.clinic.entity.Doctor;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DoctorRepository extends JpaRepository<Doctor, Long> {
    boolean existsByFullNameAndOffice_OfficeId(String fullName, Long officeId);
    boolean existsByOffice_OfficeId(Long officeId);
}
