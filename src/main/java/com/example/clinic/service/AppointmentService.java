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
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Service
public class AppointmentService {

    private final AppointmentRepository appointmentRepository;
    private final PatientRepository patientRepository;
    private final DoctorRepository doctorRepository;

    public AppointmentService(AppointmentRepository appointmentRepository,
                              PatientRepository patientRepository,
                              DoctorRepository doctorRepository) {
        this.appointmentRepository = appointmentRepository;
        this.patientRepository = patientRepository;
        this.doctorRepository = doctorRepository;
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

    public List<Appointment> getAppointmentsBySpecialization(Long specializationId) {
        return appointmentRepository.findAppointmentsBySpecializationId(specializationId);
    }

    public Page<Appointment> getAppointmentsByDoctorPage(Long doctorId, int page, int size) {
        if (page < 1) {
            throw new IllegalArgumentException("Page must be 1 or greater.");
        }
        if (size < 1) {
            throw new IllegalArgumentException("Page size must be 1 or greater.");
        }

        PageRequest pageRequest = PageRequest.of(page - 1, size, Sort.by(Sort.Direction.ASC, "date"));
        return appointmentRepository.findByDoctor_DoctorId(doctorId, pageRequest);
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

        Patient patient = patientRepository.findById(request.getPatientId())
                .orElseThrow(() -> new ResourceNotFoundException("Patient not found with id: " + request.getPatientId()));
        Doctor doctor = doctorRepository.findById(request.getDoctorId())
                .orElseThrow(() -> new ResourceNotFoundException("Doctor not found with id: " + request.getDoctorId()));

        ensureDoctorAvailable(request.getDoctorId(), request.getDate(), request.getStatus(), null);

        Appointment appointment = new Appointment();
        appointment.setPatient(patient);
        appointment.setDoctor(doctor);
        appointment.setDate(request.getDate());
        appointment.setReason(request.getReason());
        appointment.setStatus(request.getStatus());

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

    public void delete(Long id) {
        Appointment appointment = getById(id);
        appointmentRepository.delete(appointment);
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
}
