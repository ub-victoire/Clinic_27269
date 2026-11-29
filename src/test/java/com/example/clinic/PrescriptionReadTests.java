package com.example.clinic;

import com.example.clinic.entity.Prescription;
import com.example.clinic.exception.ResourceNotFoundException;
import com.example.clinic.repository.AppointmentRepository;
import com.example.clinic.repository.PrescriptionRepository;
import com.example.clinic.service.PrescriptionService;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class PrescriptionReadTests {

    @Test
    void returnsAllPrescriptions() {
        PrescriptionRepository prescriptionRepository = mock(PrescriptionRepository.class);
        PrescriptionService prescriptionService = new PrescriptionService(
                prescriptionRepository, mock(AppointmentRepository.class));
        List<Prescription> prescriptions = List.of(new Prescription(), new Prescription());
        when(prescriptionRepository.findAll()).thenReturn(prescriptions);

        assertThat(prescriptionService.getAll()).isSameAs(prescriptions);
        verify(prescriptionRepository).findAll();
    }

    @Test
    void returnsPrescriptionById() {
        PrescriptionRepository prescriptionRepository = mock(PrescriptionRepository.class);
        PrescriptionService prescriptionService = new PrescriptionService(
                prescriptionRepository, mock(AppointmentRepository.class));
        UUID id = UUID.randomUUID();
        Prescription prescription = new Prescription();
        when(prescriptionRepository.findById(id)).thenReturn(Optional.of(prescription));

        assertThat(prescriptionService.getById(id)).isSameAs(prescription);
    }

    @Test
    void throwsNotFoundWhenPrescriptionIdDoesNotExist() {
        PrescriptionRepository prescriptionRepository = mock(PrescriptionRepository.class);
        PrescriptionService prescriptionService = new PrescriptionService(
                prescriptionRepository, mock(AppointmentRepository.class));
        UUID id = UUID.randomUUID();
        when(prescriptionRepository.findById(id)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> prescriptionService.getById(id))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("Prescription not found with id: " + id);
    }
}
