package com.example.clinic.controller;

import com.example.clinic.dto.DoctorRequest;
import com.example.clinic.entity.Doctor;
import com.example.clinic.entity.Patient;
import com.example.clinic.service.DoctorService;
import com.example.clinic.service.DoctorSpecializationService;
import com.example.clinic.service.AppointmentService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/doctors")
public class DoctorController {

    private final DoctorService doctorService;
    private final DoctorSpecializationService doctorSpecializationService;
    private final AppointmentService appointmentService;

    public DoctorController(DoctorService doctorService, DoctorSpecializationService doctorSpecializationService,
                            AppointmentService appointmentService) {
        this.doctorService = doctorService;
        this.doctorSpecializationService = doctorSpecializationService;
        this.appointmentService = appointmentService;
    }

    @PostMapping
    public ResponseEntity<Doctor> create(@Valid @RequestBody DoctorRequest request) {
        Doctor saved = doctorService.create(request);
        return new ResponseEntity<>(saved, HttpStatus.CREATED);
    }

    @GetMapping
    public List<Doctor> getAll() {
        return doctorService.getAll();
    }

    @GetMapping("/specialization/{specializationName}")
    public List<Doctor> getBySpecializationName(@PathVariable String specializationName) {
        return doctorService.getBySpecializationName(specializationName);
    }

    @GetMapping("/without-office")
    public List<Doctor> getWithoutOffice() {
        return doctorService.getWithoutOffice();
    }

    @GetMapping("/search")
    public List<Doctor> searchByName(@RequestParam String name) {
        return doctorService.searchByName(name);
    }

    @GetMapping("/workload")
    public List<Object[]> getWorkload(@RequestParam LocalDate start, @RequestParam LocalDate end) {
        return doctorService.getWorkload(start, end);
    }

    @GetMapping("/{doctorId}/agenda")
    public ResponseEntity<?> getAgenda(@PathVariable Long doctorId, @RequestParam LocalDate date) {
        var agenda = appointmentService.getDoctorAgenda(doctorId, date);
        if (agenda.isEmpty()) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body("The doctor with that id does not exist");
        }
        return ResponseEntity.ok(agenda.get());
    }

    @PutMapping("/{doctorId}/specializations/{specializationId}")
    public ResponseEntity<String> addSpecialization(@PathVariable Long doctorId,
                                                     @PathVariable Long specializationId) {
        String message = doctorSpecializationService.addSpecialization(doctorId, specializationId);
        if (message.equals("The doctor with that id does not exist")
                || message.equals("The specialization with that id does not exist")) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(message);
        } else if (message.equals("The doctor already has that specialization")) {
            return ResponseEntity.status(HttpStatus.CONFLICT).body(message);
        } else {
            return ResponseEntity.ok(message);
        }
    }

    @DeleteMapping("/{doctorId}/specializations/{specializationId}")
    public ResponseEntity<String> removeSpecialization(@PathVariable Long doctorId,
                                                        @PathVariable Long specializationId) {
        String message = doctorSpecializationService.removeSpecialization(doctorId, specializationId);
        if (message.equals("The doctor with that id does not exist")
                || message.equals("The specialization with that id does not exist")) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(message);
        } else if (message.equals("The doctor does not have that specialization")) {
            return ResponseEntity.status(HttpStatus.CONFLICT).body(message);
        } else {
            return ResponseEntity.ok(message);
        }
    }

    @PatchMapping("/{doctorId}/office")
    public ResponseEntity<String> changeOffice(@PathVariable Long doctorId,
                                                @RequestParam String officeNumber) {
        String message = doctorService.changeOffice(doctorId, officeNumber);
        if (message.equals("The doctor with that id does not exist")
                || message.equals("The office with that number does not exist")) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(message);
        } else if (message.equals("The office is already occupied")) {
            return ResponseEntity.status(HttpStatus.CONFLICT).body(message);
        } else {
            return ResponseEntity.ok(message);
        }
    }

    @GetMapping("/{id}/patients")
    public List<Patient> getPatients(@PathVariable Long id) {
        return doctorService.getPatients(id);
    }

    @GetMapping("/{id}")
    public Doctor getById(@PathVariable Long id) {
        return doctorService.getById(id);
    }

    @PutMapping("/{id}")
    public Doctor update(@PathVariable Long id, @Valid @RequestBody DoctorRequest request) {
        return doctorService.update(id, request);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        doctorService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
