package com.example.clinic.controller;

import com.example.clinic.dto.AppointmentRequest;
import com.example.clinic.dto.DoctorAppointmentCountDto;
import com.example.clinic.dto.PastPendingAppointmentDto;
import com.example.clinic.entity.Appointment;
import com.example.clinic.entity.AppointmentStatus;
import com.example.clinic.service.AppointmentService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;

@RestController
@RequestMapping("/api/appointments")
public class AppointmentController {

    private final AppointmentService appointmentService;

    public AppointmentController(AppointmentService appointmentService) {
        this.appointmentService = appointmentService;
    }

    @PostMapping("/save")
    public ResponseEntity<Appointment> create(@Valid @RequestBody AppointmentRequest request) {
        Appointment saved = appointmentService.create(request);
        return new ResponseEntity<>(saved, HttpStatus.CREATED);
    }

    @GetMapping
    public List<Appointment> getAll() {
        return appointmentService.getAll();
    }

    @GetMapping("/counts-by-status")
    public List<Object[]> getAppointmentCountsByStatus() {
        return appointmentService.getAppointmentCountsByStatus();
    }

    @GetMapping("/busiest-office")
    public ResponseEntity<?> getBusiestOffice() {
        return appointmentService.getBusiestOffice()
                .<ResponseEntity<?>>map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.ok("No appointments yet"));
    }

    @PatchMapping("/doctor/{doctorId}/absence")
    public String cancelAppointmentsForDoctorOnDate(@PathVariable Long doctorId,
                                                     @RequestParam LocalDate date) {
        return appointmentService.cancelAppointmentsForDoctorOnDate(doctorId, date);
    }

    @DeleteMapping("/cancelled/before")
    public String deleteOldCancellations(@RequestParam LocalDate beforeDate) {
        return appointmentService.deleteOldCancellations(beforeDate);
    }

    @GetMapping("/status/{status}")
    public List<Appointment> getByStatus(@PathVariable AppointmentStatus status) {
        return appointmentService.getByStatus(status);
    }

    @GetMapping("/date-range")
    public List<Appointment> getByDateRange(@RequestParam String startDate, @RequestParam String endDate) {
        LocalDate start;
        LocalDate end;
        try {
            start = LocalDate.parse(startDate);
            end = LocalDate.parse(endDate);
        } catch (DateTimeParseException ex) {
            throw new IllegalArgumentException("Dates must use ISO format yyyy-MM-dd.");
        }
        if (start.isAfter(end)) {
            throw new IllegalArgumentException("startDate must be on or before endDate.");
        }
        return appointmentService.getByDateRange(start, end);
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
        if (page < 1) {
            throw new IllegalArgumentException("Page must be 1 or greater.");
        }
        if (size < 1) {
            throw new IllegalArgumentException("Page size must be 1 or greater.");
        }
        Pageable pageable = PageRequest.of(page - 1, size, Sort.by(Sort.Direction.ASC, "date"));
        return appointmentService.getAppointmentsByDoctorPage(doctorId, pageable);
    }

    @GetMapping("/{id}")
    public Appointment getById(@PathVariable Long id) {
        return appointmentService.getById(id);
    }

    @PatchMapping("/{id}/status")
    public ResponseEntity<String> updateStatus(@PathVariable Long id,
                                                @RequestParam AppointmentStatus status) {
        String message = appointmentService.updateStatus(id, status);
        if (message.equals("The appointment with that id does not exist")) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(message);
        } else if (message.startsWith("Cannot change status from ")) {
            return ResponseEntity.badRequest().body(message);
        } else {
            return ResponseEntity.ok(message);
        }
    }

    @PatchMapping("/{id}/reschedule")
    public ResponseEntity<String> reschedule(@PathVariable Long id,
                                              @RequestParam LocalDate newDate) {
        String message = appointmentService.reschedule(id, newDate);
        if (message.equals("The appointment with that id does not exist")) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(message);
        } else if (message.equals("Doctor is already booked on that date")) {
            return ResponseEntity.status(HttpStatus.CONFLICT).body(message);
        } else if (message.equals("Appointment rescheduled successfully")) {
            return ResponseEntity.ok(message);
        } else {
            return ResponseEntity.badRequest().body(message);
        }
    }

    @PutMapping("/{id}")
    public Appointment update(@PathVariable Long id, @Valid @RequestBody AppointmentRequest request) {
        return appointmentService.update(id, request);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<String> delete(@PathVariable Long id) {
        String message = appointmentService.delete(id);
        if (message.equals("That appointment has prescriptions, delete them first")) {
            return ResponseEntity.status(HttpStatus.CONFLICT)
                    .body(message);
        }
        return ResponseEntity.noContent().build();
    }
}
