package com.example.clinic.service;

import com.example.clinic.dto.AppointmentRequest;
import com.example.clinic.dto.BusiestOfficeDto;
import com.example.clinic.dto.DoctorAppointmentCountDto;
import com.example.clinic.dto.PastPendingAppointmentDto;
import com.example.clinic.entity.Appointment;
import com.example.clinic.entity.AppointmentStatus;
import com.example.clinic.entity.Doctor;
import com.example.clinic.entity.Patient;
import com.example.clinic.exception.ResourceNotFoundException;
import com.example.clinic.repository.AppointmentRepository;
import com.example.clinic.repository.DoctorRepository;
import com.example.clinic.repository.PatientRepository;
import com.example.clinic.repository.PrescriptionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Service
public class AppointmentService {

    private final AppointmentRepository appointmentRepository;
    private final PatientRepository patientRepository;
    private final DoctorRepository doctorRepository;
    private final PrescriptionRepository prescriptionRepository;

    public AppointmentService(AppointmentRepository appointmentRepository,
                              PatientRepository patientRepository,
                              DoctorRepository doctorRepository,
                              PrescriptionRepository prescriptionRepository) {
        this.appointmentRepository = appointmentRepository;
        this.patientRepository = patientRepository;
        this.doctorRepository = doctorRepository;
        this.prescriptionRepository = prescriptionRepository;
    }

    public List<Appointment> getAll() {
        return appointmentRepository.findAll();
    }

    public List<Appointment> getPendingByDoctor(Long doctorId) {
        return appointmentRepository.findByDoctor_DoctorIdAndStatusOrderByDateAsc(doctorId, AppointmentStatus.PENDING);
    }

    public List<PastPendingAppointmentDto> getPastPendingAppointments() {
        return appointmentRepository.findPastPendingAppointments(AppointmentStatus.PENDING);
    }

    public List<Appointment> getByStatus(AppointmentStatus status) {
        return appointmentRepository.findByStatusOrderByDateAsc(status);
    }

    public List<Appointment> getByDateRange(LocalDate startDate, LocalDate endDate) {
        return appointmentRepository.findByDateBetweenOrderByDateAsc(startDate, endDate);
    }

    public Optional<List<Appointment>> getDoctorAgenda(Long doctorId, LocalDate date) {
        if (!doctorRepository.existsById(doctorId)) {
            return Optional.empty();
        }
        return Optional.of(appointmentRepository.findByDoctor_DoctorIdAndDateAndStatusNotOrderByDateAsc(
                doctorId, date, AppointmentStatus.CANCELLED));
    }

    public Optional<List<Appointment>> getPatientUpcomingAppointments(String ssNumber) {
        if (!patientRepository.existsBySsNumber(ssNumber)) {
            return Optional.empty();
        }
        return Optional.of(appointmentRepository
                .findByPatient_SsNumberAndDateGreaterThanEqualAndStatusInOrderByDateAsc(
                        ssNumber, LocalDate.now(), List.of(AppointmentStatus.SCHEDULED, AppointmentStatus.CONFIRMED)));
    }

    public List<DoctorAppointmentCountDto> getAppointmentCountsByDoctor() {
        return appointmentRepository.countAppointmentsByDoctor();
    }

    public List<Object[]> getAppointmentCountsByStatus() {
        return appointmentRepository.countAppointmentsPerStatus();
    }

    public Optional<BusiestOfficeDto> getBusiestOffice() {
        return appointmentRepository.findBusiestOffices(PageRequest.of(0, 1)).stream().findFirst();
    }

    @Transactional
    public String cancelAppointmentsForDoctorOnDate(Long doctorId, LocalDate date) {
        int cancelledCount = appointmentRepository.cancelAppointmentsForDoctorOnDate(
                doctorId, date, AppointmentStatus.COMPLETED, AppointmentStatus.CANCELLED);
        return cancelledCount + " appointments cancelled";
    }

    @Transactional
    public String deleteOldCancellations(LocalDate beforeDate) {
        int deletedCount = appointmentRepository.deleteCancelledAppointmentsBefore(
                AppointmentStatus.CANCELLED, beforeDate);
        return deletedCount + " appointments deleted";
    }

    public List<Appointment> getAppointmentsBySpecialization(Long specializationId) {
        return appointmentRepository.findAppointmentsBySpecializationId(specializationId);
    }

    public Page<Appointment> getAppointmentsByDoctorPage(Long doctorId, Pageable pageable) {
        return appointmentRepository.findByDoctor_DoctorId(doctorId, pageable);
    }

    public Appointment getById(Long id) {
        return appointmentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Appointment not found with id: " + id));
    }

    public Appointment create(AppointmentRequest request) {
        if (request == null) {
            throw new IllegalArgumentException("Appointment request is required.");
        }
        if (request.getPatientId() == null) {
            throw new IllegalArgumentException("Patient id is required.");
        }
        if (request.getDoctorId() == null) {
            throw new IllegalArgumentException("Doctor id is required.");
        }
        if (request.getDate() == null) {
            throw new IllegalArgumentException("Appointment date is required.");
        }
        if (request.getDate().isBefore(LocalDate.now())) {
            throw new IllegalArgumentException("Appointment date cannot be in the past");
        }

        Patient patient = patientRepository.findById(request.getPatientId())
                .orElseThrow(() -> new ResourceNotFoundException("Patient not found with id: " + request.getPatientId()));
        Doctor doctor = doctorRepository.findById(request.getDoctorId())
                .orElseThrow(() -> new ResourceNotFoundException("Doctor not found with id: " + request.getDoctorId()));

        ensureDoctorAvailable(request.getDoctorId(), request.getDate(), AppointmentStatus.SCHEDULED, null);

        Appointment appointment = new Appointment();
        appointment.setPatient(patient);
        appointment.setDoctor(doctor);
        appointment.setDate(request.getDate());
        appointment.setReason(request.getReason());
        appointment.setStatus(AppointmentStatus.SCHEDULED);

        return appointmentRepository.save(appointment);
    }

    public Appointment update(Long id, AppointmentRequest request) {
        Appointment appointment = getById(id);

        if (request == null) {
            throw new IllegalArgumentException("Appointment request is required.");
        }
        if (request.getPatientId() == null) {
            throw new IllegalArgumentException("Patient id is required.");
        }
        if (request.getDoctorId() == null) {
            throw new IllegalArgumentException("Doctor id is required.");
        }
        if (request.getDate() == null) {
            throw new IllegalArgumentException("Appointment date is required.");
        }
        validateStatusTransition(appointment.getStatus(), request.getStatus());

        Patient patient = patientRepository.findById(request.getPatientId())
                .orElseThrow(() -> new ResourceNotFoundException("Patient not found with id: " + request.getPatientId()));
        Doctor doctor = doctorRepository.findById(request.getDoctorId())
                .orElseThrow(() -> new ResourceNotFoundException("Doctor not found with id: " + request.getDoctorId()));

        ensureDoctorAvailable(request.getDoctorId(), request.getDate(), request.getStatus(), id);

        appointment.setPatient(patient);
        appointment.setDoctor(doctor);
        appointment.setDate(request.getDate());
        appointment.setReason(request.getReason());
        appointment.setStatus(request.getStatus());

        return appointmentRepository.save(appointment);
    }

    public String updateStatus(Long id, AppointmentStatus newStatus) {
        Appointment appointment = appointmentRepository.findById(id).orElse(null);
        if (appointment == null) {
            return "The appointment with that id does not exist";
        }
        if (!isValidStatusTransition(appointment.getStatus(), newStatus)) {
            return "Cannot change status from " + appointment.getStatus() + " to " + newStatus;
        }

        appointment.setStatus(newStatus);
        appointmentRepository.save(appointment);
        return "Appointment status updated successfully";
    }

    public String reschedule(Long id, LocalDate newDate) {
        Appointment appointment = appointmentRepository.findById(id).orElse(null);
        if (appointment == null) {
            return "The appointment with that id does not exist";
        }
        if (appointment.getStatus() == AppointmentStatus.COMPLETED) {
            return "A COMPLETED appointment cannot be rescheduled";
        }
        if (appointment.getStatus() == AppointmentStatus.CANCELLED) {
            return "A CANCELLED appointment cannot be rescheduled";
        }
        if (newDate.isBefore(LocalDate.now())) {
            return "Appointment date cannot be in the past";
        }
        if (appointmentRepository.existsByDoctor_DoctorIdAndDateAndStatusNotAndAppointmentIdNot(
                appointment.getDoctor().getDoctorId(), newDate, AppointmentStatus.CANCELLED, id)) {
            return "Doctor is already booked on that date";
        }

        appointment.setDate(newDate);
        appointment.setStatus(AppointmentStatus.SCHEDULED);
        appointmentRepository.save(appointment);
        return "Appointment rescheduled successfully";
    }

    public String delete(Long id) {
        Appointment appointment = getById(id);
        if (prescriptionRepository.existsByAppointment_AppointmentId(id)) {
            return "That appointment has prescriptions, delete them first";
        }
        appointmentRepository.delete(appointment);
        return "Appointment deleted successfully";
    }

    private void ensureDoctorAvailable(Long doctorId, LocalDate date, AppointmentStatus requestedStatus,
                                       Long excludedAppointmentId) {
        if (requestedStatus == AppointmentStatus.CANCELLED) {
            return;
        }

        boolean doctorIsBooked = excludedAppointmentId == null
                ? appointmentRepository.existsByDoctor_DoctorIdAndDateAndStatusNot(
                        doctorId, date, AppointmentStatus.CANCELLED)
                : appointmentRepository.existsByDoctor_DoctorIdAndDateAndStatusNotAndAppointmentIdNot(
                        doctorId, date, AppointmentStatus.CANCELLED, excludedAppointmentId);
        if (doctorIsBooked) {
            throw new IllegalStateException("Doctor is already booked on that date");
        }
    }

    private void validateStatusTransition(AppointmentStatus currentStatus, AppointmentStatus newStatus) {
        if (!isValidStatusTransition(currentStatus, newStatus)) {
            throw new IllegalArgumentException("Cannot change status from " + currentStatus + " to " + newStatus);
        }
    }

    private boolean isValidStatusTransition(AppointmentStatus currentStatus, AppointmentStatus newStatus) {
        if (currentStatus == newStatus) {
            return true;
        }
        if (currentStatus == AppointmentStatus.SCHEDULED) {
            return newStatus == AppointmentStatus.CONFIRMED || newStatus == AppointmentStatus.CANCELLED;
        }
        if (currentStatus == AppointmentStatus.CONFIRMED) {
            return newStatus == AppointmentStatus.COMPLETED || newStatus == AppointmentStatus.CANCELLED;
        }
        return false;
    }
}
