package com.example.clinic.repository;

import com.example.clinic.entity.Appointment;
import com.example.clinic.entity.AppointmentStatus;
import com.example.clinic.dto.DoctorAppointmentCountDto;
import com.example.clinic.dto.BusiestOfficeDto;
import com.example.clinic.dto.PastPendingAppointmentDto;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.repository.query.Param;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Modifying;
import java.time.LocalDate;
import org.springframework.data.domain.Page;

import java.util.List;
import java.util.Collection;

public interface AppointmentRepository extends JpaRepository<Appointment, Long> {
    List<Appointment> findByPatient_PatientId(Long id);
    List<Appointment> findByDoctor_DoctorId(Long id);
        Page<Appointment> findByDoctor_DoctorId(Long id, Pageable pageable);
        List<Appointment> findByDoctor_DoctorIdAndStatusOrderByDateAsc(Long doctorId, AppointmentStatus status);
        List<Appointment> findByStatusOrderByDateAsc(AppointmentStatus status);
        List<Appointment> findByDateBetweenOrderByDateAsc(LocalDate startDate, LocalDate endDate);
        List<Appointment> findByDoctor_DoctorIdAndDateAndStatusNotOrderByDateAsc(
                Long doctorId, LocalDate date, AppointmentStatus status);
        List<Appointment> findByPatient_SsNumberAndDateGreaterThanEqualAndStatusInOrderByDateAsc(
                String ssNumber, LocalDate date, Collection<AppointmentStatus> statuses);
        long countByDate(LocalDate date);
        long countByStatus(AppointmentStatus status);
            boolean existsByDoctor_DoctorIdAndDateAndStatusNot(Long doctorId, LocalDate date, AppointmentStatus status);
            boolean existsByDoctor_DoctorIdAndDateAndStatusNotAndAppointmentIdNot(
                    Long doctorId, LocalDate date, AppointmentStatus status, Long appointmentId);

            @Query("SELECT a.status, COUNT(a) FROM Appointment a GROUP BY a.status")
            List<Object[]> countAppointmentsPerStatus();

            @Query("SELECT new com.example.clinic.dto.BusiestOfficeDto(o.officeId, o.roomNumber, COUNT(a)) " +
                    "FROM Appointment a JOIN a.doctor d JOIN d.office o " +
                    "GROUP BY o.officeId, o.roomNumber " +
                    "ORDER BY COUNT(a) DESC, o.officeId ASC")
            List<BusiestOfficeDto> findBusiestOffices(Pageable pageable);

            @Modifying(clearAutomatically = true, flushAutomatically = true)
            @Query("UPDATE Appointment a SET a.status = :cancelledStatus " +
                    "WHERE a.doctor.doctorId = :doctorId AND a.date = :date " +
                    "AND (a.status IS NULL OR (a.status <> :completedStatus AND a.status <> :cancelledStatus))")
            int cancelAppointmentsForDoctorOnDate(@Param("doctorId") Long doctorId,
                                                  @Param("date") LocalDate date,
                                                  @Param("completedStatus") AppointmentStatus completedStatus,
                                                  @Param("cancelledStatus") AppointmentStatus cancelledStatus);

        @Modifying(clearAutomatically = true, flushAutomatically = true)
        @Query("DELETE FROM Appointment a WHERE a.status = :cancelledStatus AND a.date < :beforeDate")
        int deleteCancelledAppointmentsBefore(@Param("cancelledStatus") AppointmentStatus cancelledStatus,
                                                                                  @Param("beforeDate") LocalDate beforeDate);

        long countByStatusAndDateBefore(AppointmentStatus status, LocalDate date);

    @Query("SELECT new com.example.clinic.dto.PastPendingAppointmentDto(a.patient.fullName, a.doctor.fullName, a.date) " +
            "FROM Appointment a " +
            "WHERE a.status = :status AND a.date < CURRENT_DATE " +
            "ORDER BY a.date ASC")
    List<PastPendingAppointmentDto> findPastPendingAppointments(@Param("status") AppointmentStatus status);

    @Query("SELECT new com.example.clinic.dto.DoctorAppointmentCountDto(d.doctorId, d.fullName, COUNT(a)) " +
            "FROM Doctor d LEFT JOIN d.appointments a " +
            "GROUP BY d.doctorId, d.fullName " +
            "ORDER BY COUNT(a) DESC, d.fullName ASC")
    List<DoctorAppointmentCountDto> countAppointmentsByDoctor();

    @Query("SELECT DISTINCT a FROM Appointment a " +
            "JOIN a.doctor d " +
            "JOIN DoctorSpecialization ds ON ds.doctor = d " +
            "JOIN ds.specialization s " +
            "WHERE s.specializationId = :specializationId")
    List<Appointment> findAppointmentsBySpecializationId(@Param("specializationId") Long specializationId);
}
