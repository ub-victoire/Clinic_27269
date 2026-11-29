package com.example.clinic.service;

import com.example.clinic.entity.Appointment;
import com.example.clinic.entity.AppointmentStatus;
import com.example.clinic.entity.Prescription;
import com.example.clinic.exception.ResourceNotFoundException;
import com.example.clinic.repository.AppointmentRepository;
import com.example.clinic.repository.PrescriptionRepository;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
public class PrescriptionService {

    private final PrescriptionRepository prescriptionRepository;
    private final AppointmentRepository appointmentRepository;

    public PrescriptionService(PrescriptionRepository prescriptionRepository,
                               AppointmentRepository appointmentRepository) {
        this.prescriptionRepository = prescriptionRepository;
        this.appointmentRepository = appointmentRepository;
    }

    public String create(Long appointmentId, Prescription prescription) {
        Appointment appointment = appointmentRepository.findById(appointmentId).orElse(null);
        if (appointment == null) {
            return "The appointment with that id does not exist";
        }
        if (appointment.getStatus() != AppointmentStatus.COMPLETED) {
            return "Prescriptions are only for COMPLETED appointments";
        }

        prescription.setPrescriptionId(null);
        prescription.setIssuedDate(LocalDate.now());
        prescription.setAppointment(appointment);
        prescriptionRepository.save(prescription);
        return "Prescription saved successfully";
    }

    public List<Prescription> getAll() {
        return prescriptionRepository.findAll();
    }

    public Prescription getById(UUID id) {
        return prescriptionRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Prescription not found with id: " + id));
    }

    public Optional<List<Prescription>> getByAppointment(Long appointmentId) {
        if (!appointmentRepository.existsById(appointmentId)) {
            return Optional.empty();
        }
        return Optional.of(prescriptionRepository.findByAppointment_AppointmentId(appointmentId));
    }

    public List<Prescription> getByPatientSsNumber(String ssNumber) {
        return prescriptionRepository.findByPatientSsNumberOrderByIssuedDateDesc(ssNumber);
    }

    public List<Object[]> getTopMedicines() {
        return prescriptionRepository.findTopMedicines();
    }

    public String update(UUID id, Prescription prescription) {
        Prescription existing = prescriptionRepository.findById(id).orElse(null);
        if (existing == null) {
            return "The prescription with that id does not exist";
        }

        existing.setMedicineName(prescription.getMedicineName());
        existing.setDosage(prescription.getDosage());
        existing.setDurationDays(prescription.getDurationDays());
        prescriptionRepository.save(existing);
        return "Prescription updated successfully";
    }

    public String delete(UUID id) {
        Prescription prescription = prescriptionRepository.findById(id).orElse(null);
        if (prescription == null) {
            return "The prescription with that id does not exist";
        }

        prescriptionRepository.delete(prescription);
        return "Prescription deleted successfully";
    }
}
