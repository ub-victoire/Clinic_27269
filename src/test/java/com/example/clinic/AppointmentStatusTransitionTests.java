package com.example.clinic;

import com.example.clinic.controller.AppointmentController;
import com.example.clinic.dto.AppointmentRequest;
import com.example.clinic.entity.Appointment;
import com.example.clinic.entity.AppointmentStatus;
import com.example.clinic.repository.AppointmentRepository;
import com.example.clinic.repository.DoctorRepository;
import com.example.clinic.repository.PatientRepository;
import com.example.clinic.repository.PrescriptionRepository;
import com.example.clinic.service.AppointmentService;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AppointmentStatusTransitionTests {

    @Test
    void permitsOnlyTheFourSpecifiedStatusTransitions() {
        for (AppointmentStatus current : AppointmentStatus.values()) {
            for (AppointmentStatus requested : AppointmentStatus.values()) {
                boolean allowed = current == AppointmentStatus.SCHEDULED
                        && (requested == AppointmentStatus.CONFIRMED || requested == AppointmentStatus.CANCELLED)
                        || current == AppointmentStatus.CONFIRMED
                        && (requested == AppointmentStatus.COMPLETED || requested == AppointmentStatus.CANCELLED);

                assertResponse(current, requested, allowed);
            }
        }
    }

    @Test
    void returnsNotFoundWhenAppointmentDoesNotExist() {
        AppointmentRepository appointmentRepository = mock(AppointmentRepository.class);
        AppointmentService appointmentService = new AppointmentService(
                appointmentRepository,
                mock(PatientRepository.class),
                mock(DoctorRepository.class),
                mock(PrescriptionRepository.class));
        AppointmentController controller = new AppointmentController(appointmentService);
        when(appointmentRepository.findById(42L)).thenReturn(Optional.empty());

        ResponseEntity<String> response = controller.updateStatus(42L, AppointmentStatus.CONFIRMED);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(response.getBody()).isEqualTo("The appointment with that id does not exist");
        verify(appointmentRepository, never()).save(any(Appointment.class));
    }

    @Test
    void generalUpdateCannotBypassStatusTransitionRules() {
        AppointmentRepository appointmentRepository = mock(AppointmentRepository.class);
        AppointmentService appointmentService = new AppointmentService(
                appointmentRepository,
                mock(PatientRepository.class),
                mock(DoctorRepository.class),
                mock(PrescriptionRepository.class));
        Appointment appointment = new Appointment();
        appointment.setStatus(AppointmentStatus.SCHEDULED);
        when(appointmentRepository.findById(1L)).thenReturn(Optional.of(appointment));

        AppointmentRequest request = new AppointmentRequest();
        request.setPatientId(10L);
        request.setDoctorId(20L);
        request.setDate(java.time.LocalDate.now());
        request.setStatus(AppointmentStatus.SCHEDULED);

        assertThatThrownBy(() -> appointmentService.update(1L, request))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Cannot change status from SCHEDULED to SCHEDULED");
        verify(appointmentRepository, never()).save(any(Appointment.class));
    }

    private void assertResponse(AppointmentStatus current, AppointmentStatus requested, boolean allowed) {
        AppointmentRepository appointmentRepository = mock(AppointmentRepository.class);
        AppointmentService appointmentService = new AppointmentService(
                appointmentRepository,
                mock(PatientRepository.class),
                mock(DoctorRepository.class),
                mock(PrescriptionRepository.class));
        AppointmentController controller = new AppointmentController(appointmentService);
        Appointment appointment = new Appointment();
        appointment.setStatus(current);
        when(appointmentRepository.findById(1L)).thenReturn(Optional.of(appointment));

        ResponseEntity<String> response = controller.updateStatus(1L, requested);

        if (allowed) {
            assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
            assertThat(response.getBody()).isEqualTo("Appointment status updated successfully");
            assertThat(appointment.getStatus()).isEqualTo(requested);
            verify(appointmentRepository).save(appointment);
        } else {
            assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
            assertThat(response.getBody())
                    .isEqualTo("Cannot change status from " + current + " to " + requested);
            assertThat(appointment.getStatus()).isEqualTo(current);
            verify(appointmentRepository, never()).save(any(Appointment.class));
        }
    }
}
