package com.example.clinic;

import com.example.clinic.dto.AppointmentRequest;
import com.example.clinic.dto.DoctorRequest;
import com.example.clinic.dto.OfficeRequest;
import com.example.clinic.dto.PatientRequest;
import com.example.clinic.entity.Office;
import com.example.clinic.service.AppointmentService;
import com.example.clinic.service.DoctorService;
import com.example.clinic.service.OfficeService;
import com.example.clinic.service.PatientService;
import com.example.clinic.service.SpecializationService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
class DuplicatePreventionTests {

    @Autowired
    private OfficeService officeService;

    @Autowired
    private PatientService patientService;

    @Autowired
    private DoctorService doctorService;

    @Autowired
    private SpecializationService specializationService;

    @Autowired
    private AppointmentService appointmentService;

    @Test
    void shouldRejectDuplicateOfficeRoomNumber() {
        String roomNumber = "DUP-OFFICE-" + System.nanoTime();

        OfficeRequest request = new OfficeRequest();
        request.setRoomNumber(roomNumber);

        officeService.create(request);

        assertThatThrownBy(() -> officeService.create(request))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("already exists");
    }

    @Test
    void shouldRejectDuplicatePatientFullName() {
        String fullName = "DUP-PATIENT-" + System.nanoTime();

        PatientRequest request = new PatientRequest();
        request.setFullName(fullName);

        patientService.create(request);

        assertThatThrownBy(() -> patientService.create(request))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("already exists");
    }

    @Test
    void shouldRejectDuplicateAppointment() {
        String roomNumber = "DUP-ROOM-APPT-" + System.nanoTime();
        OfficeRequest officeRequest = new OfficeRequest();
        officeRequest.setRoomNumber(roomNumber);
        Office office = officeService.create(officeRequest);

        String doctorName = "DUP-DOCTOR-" + System.nanoTime();
        DoctorRequest doctorRequest = new DoctorRequest();
        doctorRequest.setFullName(doctorName);
        doctorRequest.setOfficeId(office.getOfficeId());
        doctorService.create(doctorRequest);

        String patientName = "DUP-PATIENT-APPT-" + System.nanoTime();
        PatientRequest patientRequest = new PatientRequest();
        patientRequest.setFullName(patientName);
        var patient = patientService.create(patientRequest);

        String specializationName = "DUP-SPECIALIZATION-" + System.nanoTime();
        var specialization = specializationService.create(specializationName);

        var doctor = doctorService.getAll().stream()
                .filter(d -> d.getFullName().equals(doctorName))
                .findFirst()
                .orElseThrow();

        LocalDate date = LocalDate.of(2030, 1, 15);
        AppointmentRequest appointmentRequest = new AppointmentRequest();
        appointmentRequest.setPatientId(patient.getPatientId());
        appointmentRequest.setDoctorId(doctor.getDoctorId());
        appointmentRequest.setDate(date);
        appointmentRequest.setReason("Duplicate test");
        appointmentRequest.setStatus("SCHEDULED");

        appointmentService.create(appointmentRequest);

        assertThatThrownBy(() -> appointmentService.create(appointmentRequest))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("already exists");
    }
}
