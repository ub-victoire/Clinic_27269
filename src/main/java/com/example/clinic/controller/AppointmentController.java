package com.example.clinic.controller;

import com.example.clinic.dto.AppointmentRequest;
import com.example.clinic.dto.DoctorAppointmentCountDto;
import com.example.clinic.dto.PastPendingAppointmentDto;
import com.example.clinic.entity.Appointment;
import com.example.clinic.service.AppointmentService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/appointments")
public class AppointmentController {

    private final AppointmentService appointmentService;

    public AppointmentController(AppointmentService appointmentService) {
        this.appointmentService = appointmentService;
    }

    @PostMapping
    public ResponseEntity<Appointment> create(@Valid @RequestBody AppointmentRequest request) {
        Appointment saved = appointmentService.create(request);
        return new ResponseEntity<>(saved, HttpStatus.CREATED);
    }

    @GetMapping
    public List<Appointment> getAll() {
        return appointmentService.getAll();
    }

    @GetMapping("/doctor/{doctorId}/pending")
    public List<Appointment> getPendingByDoctor(@PathVariable Long doctorId) {
        return appointmentService.getPendingByDoctor(doctorId);
    }

    @GetMapping("/past-pending")
    public List<PastPendingAppointmentDto> getPastPendingAppointments() {
        return appointmentService.getPastPendingAppointments();
    }

    @GetMapping("/counts-by-doctor")
    public List<DoctorAppointmentCountDto> getAppointmentCountsByDoctor() {
        return appointmentService.getAppointmentCountsByDoctor();
    }

    @GetMapping("/specialization/{specializationId}")
    public List<Appointment> getAppointmentsBySpecialization(@PathVariable Long specializationId) {
        return appointmentService.getAppointmentsBySpecialization(specializationId);
    }

    @GetMapping("/doctor/{doctorId}/page")
    public Page<Appointment> getAppointmentsByDoctorPage(
            @PathVariable Long doctorId,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size) {
        return appointmentService.getAppointmentsByDoctorPage(doctorId, page, size);
    }

    @GetMapping("/{id}")
    public Appointment getById(@PathVariable Long id) {
        return appointmentService.getById(id);
    }

    @PutMapping("/{id}")
    public Appointment update(@PathVariable Long id, @Valid @RequestBody AppointmentRequest request) {
        return appointmentService.update(id, request);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        appointmentService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
