package com.example.clinic.repository;

import com.example.clinic.entity.Patient;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface PatientRepository extends JpaRepository<Patient, Long> {
    boolean existsByFullName(String fullName);
    boolean existsBySsNumber(String ssNumber);
    List<Patient> findByLastNameIgnoreCaseOrderByFirstNameAsc(String lastName);

    @Query("SELECT DISTINCT p FROM Patient p JOIN p.appointments a WHERE a.doctor.doctorId = :doctorId")
    List<Patient> findPatientsByDoctorId(@Param("doctorId") Long doctorId);

    @Query("SELECT p FROM Appointment a JOIN a.patient p " +
            "GROUP BY p HAVING COUNT(a) >= :minAppointments " +
            "ORDER BY COUNT(a) DESC")
    List<Patient> findFrequentPatients(@Param("minAppointments") long minAppointments);
}
