package com.example.clinic;

import com.example.clinic.dto.AppointmentRequest;
import com.example.clinic.dto.DoctorRequest;
import com.example.clinic.dto.OfficeRequest;
import com.example.clinic.dto.PatientRequest;
import com.example.clinic.entity.Office;
import com.example.clinic.entity.AppointmentStatus;
import com.example.clinic.service.AppointmentService;
import com.example.clinic.service.DoctorService;
import com.example.clinic.service.OfficeService;
import com.example.clinic.service.PatientService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class DuplicatePreventionTests {

    @Autowired
    private OfficeService officeService;

    @Autowired
    private PatientService patientService;

    @Autowired
    private DoctorService doctorService;

    @Autowired
    private AppointmentService appointmentService;

    @Autowired
    private MockMvc mockMvc;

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
        appointmentRequest.setStatus(AppointmentStatus.SCHEDULED);

        appointmentService.create(appointmentRequest);

        assertThatThrownBy(() -> appointmentService.create(appointmentRequest))
            .isInstanceOf(IllegalStateException.class)
            .hasMessage("Doctor is already booked on that date");
        }

        @Test
        void shouldReturnConflictWhenDoctorIsAlreadyBooked() throws Exception {
        String suffix = String.valueOf(System.nanoTime());
        OfficeRequest officeRequest = new OfficeRequest();
        officeRequest.setRoomNumber("HTTP-CONFLICT-ROOM-" + suffix);
        Office office = officeService.create(officeRequest);

        DoctorRequest doctorRequest = new DoctorRequest();
        doctorRequest.setFullName("HTTP-CONFLICT-DOCTOR-" + suffix);
        doctorRequest.setOfficeId(office.getOfficeId());
        var doctor = doctorService.create(doctorRequest);

        PatientRequest firstPatientRequest = new PatientRequest();
        firstPatientRequest.setFullName("HTTP-CONFLICT-PATIENT-ONE-" + suffix);
        var firstPatient = patientService.create(firstPatientRequest);
        PatientRequest secondPatientRequest = new PatientRequest();
        secondPatientRequest.setFullName("HTTP-CONFLICT-PATIENT-TWO-" + suffix);
        var secondPatient = patientService.create(secondPatientRequest);

        LocalDate date = LocalDate.of(2033, 2, 10);
        AppointmentRequest bookedRequest = new AppointmentRequest();
        bookedRequest.setPatientId(firstPatient.getPatientId());
        bookedRequest.setDoctorId(doctor.getDoctorId());
        bookedRequest.setDate(date);
        bookedRequest.setStatus(AppointmentStatus.SCHEDULED);
        appointmentService.create(bookedRequest);

        String conflictingRequest = "{\"patientId\":" + secondPatient.getPatientId()
            + ",\"doctorId\":" + doctor.getDoctorId()
            + ",\"date\":\"" + date + "\",\"status\":\"PENDING\"}";
        mockMvc.perform(post("/api/appointments")
                .contentType(MediaType.APPLICATION_JSON)
                .content(conflictingRequest))
            .andExpect(status().isConflict())
            .andExpect(jsonPath("$.message").value("Doctor is already booked on that date"));
        }

        @Test
        void cancelledAppointmentDoesNotBlockDoctorDate() {
        String suffix = String.valueOf(System.nanoTime());
        OfficeRequest officeRequest = new OfficeRequest();
        officeRequest.setRoomNumber("CANCELLED-BOOKING-ROOM-" + suffix);
        Office office = officeService.create(officeRequest);

        DoctorRequest doctorRequest = new DoctorRequest();
        doctorRequest.setFullName("CANCELLED-BOOKING-DOCTOR-" + suffix);
        doctorRequest.setOfficeId(office.getOfficeId());
        var doctor = doctorService.create(doctorRequest);

        PatientRequest patientRequest = new PatientRequest();
        patientRequest.setFullName("CANCELLED-BOOKING-PATIENT-" + suffix);
        var patient = patientService.create(patientRequest);

        LocalDate date = LocalDate.of(2033, 2, 11);
        AppointmentRequest cancelledRequest = new AppointmentRequest();
        cancelledRequest.setPatientId(patient.getPatientId());
        cancelledRequest.setDoctorId(doctor.getDoctorId());
        cancelledRequest.setDate(date);
        cancelledRequest.setStatus(AppointmentStatus.CANCELLED);
        appointmentService.create(cancelledRequest);

        AppointmentRequest activeRequest = new AppointmentRequest();
        activeRequest.setPatientId(patient.getPatientId());
        activeRequest.setDoctorId(doctor.getDoctorId());
        activeRequest.setDate(date);
        activeRequest.setStatus(AppointmentStatus.SCHEDULED);
        appointmentService.create(activeRequest);
    }

    @Test
    void missingDoctorPatientsEndpointReturnsNotFoundMessage() throws Exception {
        mockMvc.perform(get("/api/doctors/{doctorId}/patients", Long.MAX_VALUE))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("The doctor with that id does not exist"));
    }
}
