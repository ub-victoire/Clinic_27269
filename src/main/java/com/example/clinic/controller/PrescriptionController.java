package com.example.clinic.controller;

import com.example.clinic.entity.Prescription;
import com.example.clinic.service.PrescriptionService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/prescriptions")
public class PrescriptionController {

    private final PrescriptionService prescriptionService;

    public PrescriptionController(PrescriptionService prescriptionService) {
        this.prescriptionService = prescriptionService;
    }

    @PostMapping("/save")
    public ResponseEntity<String> create(@RequestParam Long appointmentId,
                                          @RequestBody Prescription prescription) {
        String message = prescriptionService.create(appointmentId, prescription);
        if (message.equals("The appointment with that id does not exist")) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(message);
        } else if (message.equals("Prescriptions are only for COMPLETED appointments")) {
            return ResponseEntity.badRequest().body(message);
        } else {
            return ResponseEntity.status(HttpStatus.CREATED).body(message);
        }
    }

    @GetMapping
    public List<Prescription> getAll() {
        return prescriptionService.getAll();
    }

    @GetMapping("/{id}")
    public Prescription getById(@PathVariable UUID id) {
        return prescriptionService.getById(id);
    }

    @GetMapping("/appointment/{appointmentId}")
    public ResponseEntity<?> getByAppointment(@PathVariable Long appointmentId) {
        var prescriptions = prescriptionService.getByAppointment(appointmentId);
        if (prescriptions.isEmpty()) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body("The appointment with that id does not exist");
        }
        return ResponseEntity.ok(prescriptions.get());
    }

    @GetMapping("/patient/{ssNumber}")
    public List<Prescription> getByPatient(@PathVariable String ssNumber) {
        return prescriptionService.getByPatientSsNumber(ssNumber);
    }

    @GetMapping("/stats/top-medicines")
    public List<Object[]> getTopMedicines() {
        return prescriptionService.getTopMedicines();
    }

    @PutMapping("/update/{id}")
    public ResponseEntity<String> update(@PathVariable UUID id, @RequestBody Prescription prescription) {
        String message = prescriptionService.update(id, prescription);
        if (message.equals("The prescription with that id does not exist")) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(message);
        } else {
            return ResponseEntity.ok(message);
        }
    }

    @DeleteMapping("/delete/{id}")
    public ResponseEntity<String> delete(@PathVariable UUID id) {
        String message = prescriptionService.delete(id);
        if (message.equals("The prescription with that id does not exist")) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(message);
        } else {
            return ResponseEntity.ok(message);
        }
    }
}
