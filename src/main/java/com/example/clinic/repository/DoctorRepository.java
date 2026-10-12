package com.example.clinic.repository;

import com.example.clinic.entity.Doctor;
import com.example.clinic.entity.AppointmentStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface DoctorRepository extends JpaRepository<Doctor, Long> {
    boolean existsByFullNameAndOffice_OfficeId(String fullName, Long officeId);
    boolean existsByFullNameAndOfficeIsNull(String fullName);
    boolean existsByOffice_OfficeId(Long officeId);
    boolean existsByOffice_OfficeIdAndDoctorIdNot(Long officeId, Long doctorId);

    @Query("SELECT DISTINCT d FROM Doctor d JOIN d.specializations s " +
            "WHERE LOWER(s.name) = LOWER(:specializationName)")
    List<Doctor> findBySpecializationNameIgnoreCase(@Param("specializationName") String specializationName);

    @Query("SELECT d FROM Doctor d WHERE d.office IS NULL ORDER BY d.lastName ASC")
    List<Doctor> findDoctorsWithoutOffice();

    @Query("SELECT d FROM Doctor d " +
            "WHERE LOWER(d.firstName) LIKE LOWER(CONCAT('%', :name, '%')) " +
            "OR LOWER(d.lastName) LIKE LOWER(CONCAT('%', :name, '%')) " +
            "ORDER BY d.lastName ASC")
    List<Doctor> searchByName(@Param("name") String name);

    @Query("SELECT d.firstName, d.lastName, COUNT(a) FROM Doctor d " +
            "JOIN d.appointments a " +
            "WHERE a.status = :status AND a.date BETWEEN :start AND :end " +
            "GROUP BY d.doctorId, d.firstName, d.lastName " +
            "ORDER BY COUNT(a) DESC")
    List<Object[]> findWorkload(@Param("status") AppointmentStatus status,
                                @Param("start") java.time.LocalDate start,
                                @Param("end") java.time.LocalDate end);
}
