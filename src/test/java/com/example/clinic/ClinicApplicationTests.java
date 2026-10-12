package com.example.clinic;

import com.example.clinic.entity.Appointment;
import com.example.clinic.entity.AppointmentStatus;
import com.example.clinic.entity.AppointmentStatusConverter;
import com.example.clinic.entity.Doctor;
import com.example.clinic.entity.DoctorSpecialization;
import com.example.clinic.entity.DoctorSpecializationId;
import com.example.clinic.entity.Office;
import com.example.clinic.entity.Patient;
import com.example.clinic.entity.Prescription;
import com.example.clinic.entity.Specialization;
import com.example.clinic.dto.PatientRequest;
import com.example.clinic.dto.DoctorRequest;
import com.example.clinic.controller.AppointmentController;
import com.example.clinic.repository.AppointmentRepository;
import com.example.clinic.repository.DoctorRepository;
import com.example.clinic.repository.DoctorSpecializationRepository;
import com.example.clinic.repository.OfficeRepository;
import com.example.clinic.repository.PatientRepository;
import com.example.clinic.repository.PrescriptionRepository;
import com.example.clinic.repository.SpecializationRepository;
import com.example.clinic.service.PatientService;
import com.example.clinic.service.AppointmentService;
import com.example.clinic.service.DoctorService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.http.ResponseEntity;
import org.springframework.http.MediaType;

import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class ClinicApplicationTests {

	@Autowired
	private AppointmentRepository appointmentRepository;

	@Autowired
	private PrescriptionRepository prescriptionRepository;

	@Autowired
	private AppointmentService appointmentService;

	@Autowired
	private DoctorRepository doctorRepository;

	@Autowired
	private DoctorService doctorService;

	@Autowired
	private DoctorSpecializationRepository doctorSpecializationRepository;

	@Autowired
	private OfficeRepository officeRepository;

	@Autowired
	private PatientRepository patientRepository;

	@Autowired
	private PatientService patientService;

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private SpecializationRepository specializationRepository;

	@Test
	void contextLoads() {
	}

	@Test
	@Transactional
	void servesDoctorAgendaPatientUpcomingSearchAndDashboardSummary() throws Exception {
		String suffix = UUID.randomUUID().toString();
		LocalDate today = LocalDate.now();
		Office office = officeRepository.saveAndFlush(new Office("D-ROOM-" + suffix));
		Doctor doctor = new Doctor();
		doctor.setNameParts("Giselle", "Alpha-" + suffix);
		doctor.setOffice(office);
		doctor = doctorRepository.saveAndFlush(doctor);
		Patient patient = new Patient("D-PATIENT-" + suffix);
		patient.setSsNumber("D-SS-" + suffix);
		patient = patientRepository.saveAndFlush(patient);

		Appointment agendaScheduled = appointmentRepository.saveAndFlush(new Appointment(
				patient, doctor, today, "Agenda scheduled", AppointmentStatus.SCHEDULED));
		appointmentRepository.saveAndFlush(new Appointment(
				patient, doctor, today, "Agenda cancelled", AppointmentStatus.CANCELLED));
		appointmentRepository.saveAndFlush(new Appointment(
				patient, doctor, today, "Agenda completed", AppointmentStatus.COMPLETED));
		Appointment upcomingToday = agendaScheduled;
		Appointment upcomingConfirmed = appointmentRepository.saveAndFlush(new Appointment(
				patient, doctor, today.plusDays(1), "Upcoming confirmed", AppointmentStatus.CONFIRMED));
		appointmentRepository.saveAndFlush(new Appointment(
				patient, doctor, today.plusDays(2), "Upcoming cancelled", AppointmentStatus.CANCELLED));
		appointmentRepository.saveAndFlush(new Appointment(
				patient, doctor, today.minusDays(1), "Past scheduled", AppointmentStatus.SCHEDULED));
		appointmentRepository.saveAndFlush(new Appointment(
				patient, doctor, today.plusDays(3), "Upcoming completed", AppointmentStatus.COMPLETED));

		mockMvc.perform(get("/api/doctors/{doctorId}/agenda", doctor.getDoctorId()).param("date", today.toString()))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.length()").value(2))
				.andExpect(jsonPath("$[*].status").value(
						org.hamcrest.Matchers.containsInAnyOrder("SCHEDULED", "COMPLETED")));
		mockMvc.perform(get("/api/doctors/{doctorId}/agenda", Long.MAX_VALUE).param("date", today.toString()))
				.andExpect(status().isNotFound())
				.andExpect(content().string("The doctor with that id does not exist"));

		mockMvc.perform(get("/api/patients/{ssNumber}/upcoming", patient.getSsNumber()))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.length()").value(2))
				.andExpect(jsonPath("$[0].appointmentId").value(upcomingToday.getAppointmentId()))
				.andExpect(jsonPath("$[1].appointmentId").value(upcomingConfirmed.getAppointmentId()));
		mockMvc.perform(get("/api/patients/{ssNumber}/upcoming", "missing-" + suffix))
				.andExpect(status().isNotFound())
				.andExpect(content().string("That patient with that ssnumber does not exist"));

		mockMvc.perform(get("/api/doctors/search").param("name", "gIs"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$[0].doctorId").value(doctor.getDoctorId()));

		String summary = mockMvc.perform(get("/api/dashboard/summary"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.patients").value(patientRepository.count()))
				.andExpect(jsonPath("$.doctors").value(doctorRepository.count()))
				.andExpect(jsonPath("$.freeOffices").value(officeRepository.findFreeOffices().size()))
				.andExpect(jsonPath("$.appointmentsToday").value(appointmentRepository.countByDate(today)))
				.andExpect(jsonPath("$.scheduled").value(appointmentRepository.countByStatus(AppointmentStatus.SCHEDULED)))
				.andExpect(jsonPath("$.prescriptions").value(prescriptionRepository.count()))
				.andReturn().getResponse().getContentAsString();
		assertThat(summary.indexOf("\"patients\"")).isLessThan(summary.indexOf("\"doctors\""));
		assertThat(summary.indexOf("\"doctors\"")).isLessThan(summary.indexOf("\"freeOffices\""));
		assertThat(summary.indexOf("\"freeOffices\"")).isLessThan(summary.indexOf("\"appointmentsToday\""));
		assertThat(summary.indexOf("\"appointmentsToday\"")).isLessThan(summary.indexOf("\"scheduled\""));
		assertThat(summary.indexOf("\"scheduled\"")).isLessThan(summary.indexOf("\"prescriptions\""));
	}

	@Test
	@Transactional
	void returnsTopMedicinesAndCompletedDoctorWorkload() throws Exception {
		String suffix = UUID.randomUUID().toString();
		LocalDate start = LocalDate.of(2039, 10, 1);
		LocalDate end = LocalDate.of(2039, 10, 31);
		Doctor busyDoctor = doctorRepository.saveAndFlush(new Doctor("Busy " + suffix, null));
		Doctor otherDoctor = doctorRepository.saveAndFlush(new Doctor("Other " + suffix, null));
		Patient patient = patientRepository.saveAndFlush(new Patient("Bonus Patient " + suffix));

		Appointment startAppointment = appointmentRepository.saveAndFlush(new Appointment(
				patient, busyDoctor, start, "Start boundary", AppointmentStatus.COMPLETED));
		Appointment endAppointment = appointmentRepository.saveAndFlush(new Appointment(
				patient, busyDoctor, end, "End boundary", AppointmentStatus.COMPLETED));
		appointmentRepository.saveAndFlush(new Appointment(
				patient, busyDoctor, start.plusDays(1), "Not completed", AppointmentStatus.SCHEDULED));
		appointmentRepository.saveAndFlush(new Appointment(
				patient, otherDoctor, start.minusDays(1), "Outside date range", AppointmentStatus.COMPLETED));
		appointmentRepository.saveAndFlush(new Appointment(
				patient, otherDoctor, end, "Only scheduled", AppointmentStatus.SCHEDULED));

		savePrescription(startAppointment, "Common medicine " + suffix);
		savePrescription(endAppointment, "Common medicine " + suffix);
		savePrescription(endAppointment, "Other medicine " + suffix);

		mockMvc.perform(get("/api/prescriptions/stats/top-medicines"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.length()").value(2))
				.andExpect(jsonPath("$[0][0]").value("Common medicine " + suffix))
				.andExpect(jsonPath("$[0][1]").value(2))
				.andExpect(jsonPath("$[1][0]").value("Other medicine " + suffix))
				.andExpect(jsonPath("$[1][1]").value(1));

		mockMvc.perform(get("/api/doctors/workload")
						.param("start", start.toString())
						.param("end", end.toString()))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.length()").value(1))
				.andExpect(jsonPath("$[0][0]").value(busyDoctor.getFirstName()))
				.andExpect(jsonPath("$[0][1]").value(busyDoctor.getLastName()))
				.andExpect(jsonPath("$[0][2]").value(2));
	}

	private void savePrescription(Appointment appointment, String medicineName) {
		Prescription prescription = new Prescription();
		prescription.setMedicineName(medicineName);
		prescription.setDosage("1 tablet daily");
		prescription.setDurationDays(5);
		prescription.setIssuedDate(LocalDate.now());
		prescription.setAppointment(appointment);
		prescriptionRepository.saveAndFlush(prescription);
	}

	@Test
	void readsLegacyMixedCaseAppointmentStatuses() {
		AppointmentStatusConverter converter = new AppointmentStatusConverter();

		assertThat(converter.convertToEntityAttribute("Scheduled")).isEqualTo(AppointmentStatus.SCHEDULED);
		assertThat(AppointmentStatus.fromJson("scheduled")).isEqualTo(AppointmentStatus.SCHEDULED);
	}

	@Test
	@Transactional
	void savesPrescriptionsOnlyForCompletedAppointments() throws Exception {
		String suffix = UUID.randomUUID().toString();
		Office office = officeRepository.saveAndFlush(new Office("C1-ROOM-" + suffix));
		Doctor doctor = doctorRepository.saveAndFlush(new Doctor("C1-DOCTOR-" + suffix, office));
		Patient patient = patientRepository.saveAndFlush(new Patient("C1-PATIENT-" + suffix));
		Appointment completed = appointmentRepository.saveAndFlush(new Appointment(
				patient, doctor, LocalDate.now(), "Completed visit", AppointmentStatus.COMPLETED));
		Appointment scheduled = appointmentRepository.saveAndFlush(new Appointment(
				patient, doctor, LocalDate.now().plusDays(1), "Scheduled visit", AppointmentStatus.SCHEDULED));

		String prescriptionBody = "{\"medicineName\":\"Medicine " + suffix
				+ "\",\"dosage\":\"1 tablet daily\",\"durationDays\":7,"
				+ "\"issuedDate\":\"2000-01-01\"}";
		mockMvc.perform(post("/api/prescriptions/save")
						.param("appointmentId", completed.getAppointmentId().toString())
						.contentType(MediaType.APPLICATION_JSON)
						.content(prescriptionBody))
				.andExpect(status().isCreated())
				.andExpect(content().string("Prescription saved successfully"));

		Prescription saved = prescriptionRepository.findAll().stream()
				.filter(prescription -> prescription.getMedicineName().equals("Medicine " + suffix))
				.findFirst().orElseThrow();
		assertThat(saved.getPrescriptionId()).isNotNull();
		assertThat(saved.getIssuedDate()).isEqualTo(LocalDate.now());
		assertThat(saved.getAppointment().getAppointmentId()).isEqualTo(completed.getAppointmentId());

		mockMvc.perform(post("/api/prescriptions/save")
						.param("appointmentId", scheduled.getAppointmentId().toString())
						.contentType(MediaType.APPLICATION_JSON)
						.content(prescriptionBody))
				.andExpect(status().isBadRequest())
				.andExpect(content().string("Prescriptions are only for COMPLETED appointments"));
		mockMvc.perform(post("/api/prescriptions/save")
						.param("appointmentId", String.valueOf(Long.MAX_VALUE))
						.contentType(MediaType.APPLICATION_JSON)
						.content(prescriptionBody))
				.andExpect(status().isNotFound())
				.andExpect(content().string("The appointment with that id does not exist"));
	}

	@Test
	@Transactional
	void getsPrescriptionsForExistingAppointmentAndNotFoundForMissingAppointment() throws Exception {
		String suffix = UUID.randomUUID().toString();
		Office office = officeRepository.saveAndFlush(new Office("C2-ROOM-" + suffix));
		Doctor doctor = doctorRepository.saveAndFlush(new Doctor("C2-DOCTOR-" + suffix, office));
		Patient patient = patientRepository.saveAndFlush(new Patient("C2-PATIENT-" + suffix));
		Appointment appointment = appointmentRepository.saveAndFlush(new Appointment(
				patient, doctor, LocalDate.now(), "Appointment prescriptions", AppointmentStatus.COMPLETED));

		mockMvc.perform(get("/api/prescriptions/appointment/{appointmentId}", appointment.getAppointmentId()))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$").isArray())
				.andExpect(jsonPath("$.length()").value(0));

		Prescription prescription = new Prescription();
		prescription.setMedicineName("C2 medicine " + suffix);
		prescription.setDosage("2 per day");
		prescription.setDurationDays(4);
		prescription.setIssuedDate(LocalDate.now());
		prescription.setAppointment(appointment);
		prescriptionRepository.saveAndFlush(prescription);
		mockMvc.perform(get("/api/prescriptions/appointment/{appointmentId}", appointment.getAppointmentId()))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$[0].medicineName").value("C2 medicine " + suffix));
		mockMvc.perform(get("/api/prescriptions/appointment/{appointmentId}", Long.MAX_VALUE))
				.andExpect(status().isNotFound())
				.andExpect(content().string("The appointment with that id does not exist"));
	}

	@Test
	@Transactional
	void getsPatientPrescriptionHistoryBySocialSecurityNumberNewestFirst() throws Exception {
		String suffix = UUID.randomUUID().toString();
		String ssNumber = "C3-SS-" + suffix;
		Office office = officeRepository.saveAndFlush(new Office("C3-ROOM-" + suffix));
		Doctor doctor = doctorRepository.saveAndFlush(new Doctor("C3-DOCTOR-" + suffix, office));
		Patient patient = new Patient("C3-PATIENT-" + suffix);
		patient.setSsNumber(ssNumber);
		patient = patientRepository.saveAndFlush(patient);
		Patient unrelated = new Patient("C3-OTHER-PATIENT-" + suffix);
		unrelated.setSsNumber("C3-OTHER-SS-" + suffix);
		unrelated = patientRepository.saveAndFlush(unrelated);
		Appointment firstAppointment = appointmentRepository.saveAndFlush(new Appointment(
				patient, doctor, LocalDate.now(), "C3 first", AppointmentStatus.COMPLETED));
		Appointment secondAppointment = appointmentRepository.saveAndFlush(new Appointment(
				patient, doctor, LocalDate.now(), "C3 second", AppointmentStatus.COMPLETED));
		Appointment otherAppointment = appointmentRepository.saveAndFlush(new Appointment(
				unrelated, doctor, LocalDate.now(), "C3 unrelated", AppointmentStatus.COMPLETED));
		Prescription older = new Prescription();
		older.setMedicineName("C3 older " + suffix);
		older.setDosage("once");
		older.setDurationDays(1);
		older.setIssuedDate(LocalDate.now().minusDays(2));
		older.setAppointment(firstAppointment);
		prescriptionRepository.saveAndFlush(older);
		Prescription newer = new Prescription();
		newer.setMedicineName("C3 newer " + suffix);
		newer.setDosage("twice");
		newer.setDurationDays(2);
		newer.setIssuedDate(LocalDate.now());
		newer.setAppointment(secondAppointment);
		prescriptionRepository.saveAndFlush(newer);
		Prescription other = new Prescription();
		other.setMedicineName("C3 unrelated " + suffix);
		other.setDosage("once");
		other.setDurationDays(1);
		other.setIssuedDate(LocalDate.now());
		other.setAppointment(otherAppointment);
		prescriptionRepository.saveAndFlush(other);

		mockMvc.perform(get("/api/prescriptions/patient/{ssNumber}", ssNumber))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$[0].medicineName").value("C3 newer " + suffix))
				.andExpect(jsonPath("$[1].medicineName").value("C3 older " + suffix))
				.andExpect(jsonPath("$.length()").value(2));
		mockMvc.perform(get("/api/prescriptions/patient/{ssNumber}", "C3-MISSING-" + suffix))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.length()").value(0));
	}

	@Test
	@Transactional
	void updatesAndDeletesPrescriptionWhilePreservingItsAssociationAndProtectingAppointments() throws Exception {
		String suffix = UUID.randomUUID().toString();
		Office office = officeRepository.saveAndFlush(new Office("C4-ROOM-" + suffix));
		Doctor doctor = doctorRepository.saveAndFlush(new Doctor("C4-DOCTOR-" + suffix, office));
		Patient patient = patientRepository.saveAndFlush(new Patient("C4-PATIENT-" + suffix));
		Appointment appointment = appointmentRepository.saveAndFlush(new Appointment(
				patient, doctor, LocalDate.now(), "C4 visit", AppointmentStatus.COMPLETED));
		Prescription prescription = new Prescription();
		prescription.setMedicineName("C4 old " + suffix);
		prescription.setDosage("once");
		prescription.setDurationDays(3);
		prescription.setIssuedDate(LocalDate.now().minusDays(1));
		prescription.setAppointment(appointment);
		prescription = prescriptionRepository.saveAndFlush(prescription);
		UUID prescriptionId = prescription.getPrescriptionId();
		LocalDate issuedDate = prescription.getIssuedDate();

		String updateBody = "{\"medicineName\":\"C4 updated " + suffix
				+ "\",\"dosage\":\"twice\",\"durationDays\":5,"
				+ "\"issuedDate\":\"2000-01-01\",\"appointment\":null}";
		mockMvc.perform(put("/api/prescriptions/update/{id}", prescriptionId)
						.contentType(MediaType.APPLICATION_JSON)
						.content(updateBody))
				.andExpect(status().isOk())
				.andExpect(content().string("Prescription updated successfully"));
		Prescription updated = prescriptionRepository.findById(prescriptionId).orElseThrow();
		assertThat(updated.getMedicineName()).isEqualTo("C4 updated " + suffix);
		assertThat(updated.getDosage()).isEqualTo("twice");
		assertThat(updated.getDurationDays()).isEqualTo(5);
		assertThat(updated.getPrescriptionId()).isEqualTo(prescriptionId);
		assertThat(updated.getIssuedDate()).isEqualTo(issuedDate);
		assertThat(updated.getAppointment().getAppointmentId()).isEqualTo(appointment.getAppointmentId());
		mockMvc.perform(put("/api/prescriptions/update/{id}", UUID.randomUUID())
						.contentType(MediaType.APPLICATION_JSON)
						.content(updateBody))
				.andExpect(status().isNotFound())
				.andExpect(content().string("The prescription with that id does not exist"));

		mockMvc.perform(delete("/api/appointments/{id}", appointment.getAppointmentId()))
				.andExpect(status().isConflict())
				.andExpect(content().string("That appointment has prescriptions, delete them first"));
		mockMvc.perform(delete("/api/prescriptions/delete/{id}", prescriptionId))
				.andExpect(status().isOk())
				.andExpect(content().string("Prescription deleted successfully"));
		mockMvc.perform(delete("/api/prescriptions/delete/{id}", prescriptionId))
				.andExpect(status().isNotFound())
				.andExpect(content().string("The prescription with that id does not exist"));
		mockMvc.perform(delete("/api/appointments/{id}", appointment.getAppointmentId()))
				.andExpect(status().isNoContent());
	}

	@Test
	@Transactional
	void savesAppointmentsAtSaveEndpointWithScheduledStatusAndRejectsPastDates() throws Exception {
		String suffix = UUID.randomUUID().toString();
		Office office = officeRepository.saveAndFlush(new Office("B1-ROOM-" + suffix));
		Doctor doctor = doctorRepository.saveAndFlush(new Doctor("B1-DOCTOR-" + suffix, office));
		Patient patient = patientRepository.saveAndFlush(new Patient("B1-PATIENT-" + suffix));
		LocalDate appointmentDate = LocalDate.now().plusDays(2);
		String request = "{\"patientId\":" + patient.getPatientId()
				+ ",\"doctorId\":" + doctor.getDoctorId()
				+ ",\"date\":\"" + appointmentDate + "\",\"status\":\"CANCELLED\"}";

		mockMvc.perform(post("/api/appointments/save")
						.contentType(MediaType.APPLICATION_JSON)
						.content(request))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.status").value("SCHEDULED"));

		String pastRequest = "{\"patientId\":" + patient.getPatientId()
				+ ",\"doctorId\":" + doctor.getDoctorId()
				+ ",\"date\":\"" + LocalDate.now().minusDays(1) + "\"}";
		mockMvc.perform(post("/api/appointments/save")
						.contentType(MediaType.APPLICATION_JSON)
						.content(pastRequest))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("Appointment date cannot be in the past"));
	}

	@Test
	@Transactional
	void enforcesStatusTransitionsAndPreventsGeneralUpdateFromBypassingThem() throws Exception {
		String suffix = UUID.randomUUID().toString();
		Office office = officeRepository.saveAndFlush(new Office("B2-ROOM-" + suffix));
		Doctor doctor = doctorRepository.saveAndFlush(new Doctor("B2-DOCTOR-" + suffix, office));
		Patient patient = patientRepository.saveAndFlush(new Patient("B2-PATIENT-" + suffix));
		LocalDate date = LocalDate.now().plusDays(4);
		Appointment appointment = appointmentRepository.saveAndFlush(
				new Appointment(patient, doctor, date, "Status transitions", AppointmentStatus.SCHEDULED));

		mockMvc.perform(patch("/api/appointments/{id}/status", appointment.getAppointmentId())
						.param("status", "CONFIRMED"))
				.andExpect(status().isOk())
				.andExpect(content().string("Appointment status updated successfully"));
		mockMvc.perform(patch("/api/appointments/{id}/status", appointment.getAppointmentId())
						.param("status", "COMPLETED"))
				.andExpect(status().isOk())
				.andExpect(content().string("Appointment status updated successfully"));
		mockMvc.perform(patch("/api/appointments/{id}/status", appointment.getAppointmentId())
						.param("status", "CANCELLED"))
				.andExpect(status().isBadRequest())
				.andExpect(content().string("Cannot change status from COMPLETED to CANCELLED"));
		mockMvc.perform(patch("/api/appointments/{id}/status", Long.MAX_VALUE)
						.param("status", "COMPLETED"))
				.andExpect(status().isNotFound())
				.andExpect(content().string("The appointment with that id does not exist"));

		Appointment scheduled = appointmentRepository.saveAndFlush(
				new Appointment(patient, doctor, date.plusDays(1), "General update", AppointmentStatus.SCHEDULED));
		String update = "{\"patientId\":" + patient.getPatientId()
				+ ",\"doctorId\":" + doctor.getDoctorId()
				+ ",\"date\":\"" + date.plusDays(1) + "\",\"status\":\"COMPLETED\"}";
		mockMvc.perform(put("/api/appointments/{id}", scheduled.getAppointmentId())
						.contentType(MediaType.APPLICATION_JSON)
						.content(update))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("Cannot change status from SCHEDULED to COMPLETED"));
	}

	@Test
	@Transactional
	void reschedulesAppointmentsWithRequiredValidationAndStatusReset() throws Exception {
		String suffix = UUID.randomUUID().toString();
		Office office = officeRepository.saveAndFlush(new Office("B3-ROOM-" + suffix));
		Doctor doctor = doctorRepository.saveAndFlush(new Doctor("B3-DOCTOR-" + suffix, office));
		Patient patient = patientRepository.saveAndFlush(new Patient("B3-PATIENT-" + suffix));
		LocalDate initialDate = LocalDate.now().plusDays(3);
		LocalDate newDate = LocalDate.now().plusDays(8);
		Appointment appointment = appointmentRepository.saveAndFlush(
				new Appointment(patient, doctor, initialDate, "Reschedule", AppointmentStatus.CONFIRMED));
		appointmentRepository.saveAndFlush(new Appointment(
				patient, doctor, newDate.plusDays(1), "Conflicting date", AppointmentStatus.PENDING));

		mockMvc.perform(patch("/api/appointments/{id}/reschedule", appointment.getAppointmentId())
						.param("newDate", newDate.toString()))
				.andExpect(status().isOk())
				.andExpect(content().string("Appointment rescheduled successfully"));
		Appointment rescheduled = appointmentRepository.findById(appointment.getAppointmentId()).orElseThrow();
		assertThat(rescheduled.getDate()).isEqualTo(newDate);
		assertThat(rescheduled.getStatus()).isEqualTo(AppointmentStatus.SCHEDULED);

		mockMvc.perform(patch("/api/appointments/{id}/reschedule", appointment.getAppointmentId())
						.param("newDate", newDate.plusDays(1).toString()))
				.andExpect(status().isConflict())
				.andExpect(content().string("Doctor is already booked on that date"));
		mockMvc.perform(patch("/api/appointments/{id}/reschedule", appointment.getAppointmentId())
						.param("newDate", LocalDate.now().minusDays(1).toString()))
				.andExpect(status().isBadRequest())
				.andExpect(content().string("Appointment date cannot be in the past"));
		mockMvc.perform(patch("/api/appointments/{id}/reschedule", Long.MAX_VALUE)
						.param("newDate", newDate.toString()))
				.andExpect(status().isNotFound())
				.andExpect(content().string("The appointment with that id does not exist"));

		Appointment completed = appointmentRepository.saveAndFlush(new Appointment(
				patient, doctor, newDate.plusDays(2), "Completed", AppointmentStatus.COMPLETED));
		mockMvc.perform(patch("/api/appointments/{id}/reschedule", completed.getAppointmentId())
						.param("newDate", newDate.plusDays(3).toString()))
				.andExpect(status().isBadRequest())
				.andExpect(content().string("A COMPLETED appointment cannot be rescheduled"));
		Appointment cancelled = appointmentRepository.saveAndFlush(new Appointment(
				patient, doctor, newDate.plusDays(4), "Cancelled", AppointmentStatus.CANCELLED));
		mockMvc.perform(patch("/api/appointments/{id}/reschedule", cancelled.getAppointmentId())
						.param("newDate", newDate.plusDays(5).toString()))
				.andExpect(status().isBadRequest())
				.andExpect(content().string("A CANCELLED appointment cannot be rescheduled"));
	}

	@Test
	@Transactional
	void addsSpecializationWithoutReplacingExistingAndReportsConflictsAndMissingRecords() throws Exception {
		String suffix = UUID.randomUUID().toString();
		Doctor doctor = doctorRepository.saveAndFlush(new Doctor("A1-DOCTOR-" + suffix, null));
		Specialization existing = specializationRepository.saveAndFlush(new Specialization("A1-EXISTING-" + suffix));
		Specialization requested = specializationRepository.saveAndFlush(new Specialization("A1-REQUESTED-" + suffix));
		doctorSpecializationRepository.saveAndFlush(new DoctorSpecialization(doctor, existing));

		mockMvc.perform(put("/api/doctors/{doctorId}/specializations/{specializationId}",
						doctor.getDoctorId(), requested.getSpecializationId()))
				.andExpect(status().isOk())
				.andExpect(content().string("Specialization added to the doctor"));

		assertThat(doctorSpecializationRepository.findByDoctor_DoctorId(doctor.getDoctorId()))
				.extracting(link -> link.getSpecialization().getSpecializationId())
				.containsExactlyInAnyOrder(existing.getSpecializationId(), requested.getSpecializationId());

		mockMvc.perform(put("/api/doctors/{doctorId}/specializations/{specializationId}",
						doctor.getDoctorId(), requested.getSpecializationId()))
				.andExpect(status().isConflict())
				.andExpect(content().string("The doctor already has that specialization"));
		mockMvc.perform(put("/api/doctors/{doctorId}/specializations/{specializationId}",
						Long.MAX_VALUE, requested.getSpecializationId()))
				.andExpect(status().isNotFound())
				.andExpect(content().string("The doctor with that id does not exist"));
		mockMvc.perform(put("/api/doctors/{doctorId}/specializations/{specializationId}",
						doctor.getDoctorId(), Long.MAX_VALUE))
				.andExpect(status().isNotFound())
				.andExpect(content().string("The specialization with that id does not exist"));
	}

	@Test
	@Transactional
	void removesOnlyDoctorSpecializationAssociation() throws Exception {
		String suffix = UUID.randomUUID().toString();
		Doctor doctor = doctorRepository.saveAndFlush(new Doctor("A2-DOCTOR-" + suffix, null));
		Specialization specialization = specializationRepository.saveAndFlush(new Specialization("A2-SPECIALIZATION-" + suffix));
		DoctorSpecializationId associationId = new DoctorSpecializationId(
				doctor.getDoctorId(), specialization.getSpecializationId());
		doctorSpecializationRepository.saveAndFlush(new DoctorSpecialization(doctor, specialization));

		mockMvc.perform(delete("/api/doctors/{doctorId}/specializations/{specializationId}",
						doctor.getDoctorId(), specialization.getSpecializationId()))
				.andExpect(status().isOk())
				.andExpect(content().string("Specialization removed from the doctor"));

		assertThat(doctorSpecializationRepository.existsById(associationId)).isFalse();
		assertThat(specializationRepository.existsById(specialization.getSpecializationId())).isTrue();

		mockMvc.perform(delete("/api/doctors/{doctorId}/specializations/{specializationId}",
						doctor.getDoctorId(), specialization.getSpecializationId()))
				.andExpect(status().isConflict())
				.andExpect(content().string("The doctor does not have that specialization"));
		mockMvc.perform(delete("/api/doctors/{doctorId}/specializations/{specializationId}",
						Long.MAX_VALUE, specialization.getSpecializationId()))
				.andExpect(status().isNotFound())
				.andExpect(content().string("The doctor with that id does not exist"));
		mockMvc.perform(delete("/api/doctors/{doctorId}/specializations/{specializationId}",
						doctor.getDoctorId(), Long.MAX_VALUE))
				.andExpect(status().isNotFound())
				.andExpect(content().string("The specialization with that id does not exist"));
	}

	@Test
	@Transactional
	void listsUnassignedOfficesInRoomNumberOrder() throws Exception {
		String suffix = UUID.randomUUID().toString();
		Office secondFree = officeRepository.saveAndFlush(new Office("A3-FREE-02-" + suffix));
		Office assigned = officeRepository.saveAndFlush(new Office("A3-ASSIGNED-" + suffix));
		Office firstFree = officeRepository.saveAndFlush(new Office("A3-FREE-01-" + suffix));
		doctorRepository.saveAndFlush(new Doctor("A3-DOCTOR-" + suffix, assigned));

		var freeOffices = officeRepository.findFreeOffices().stream()
				.filter(office -> List.of(firstFree.getOfficeId(), secondFree.getOfficeId())
						.contains(office.getOfficeId()))
				.toList();
		assertThat(freeOffices).extracting(Office::getOfficeId)
				.containsExactly(firstFree.getOfficeId(), secondFree.getOfficeId());
		mockMvc.perform(get("/api/offices/free"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$[?(@.officeId == " + assigned.getOfficeId() + ")]").isEmpty());
	}

	@Test
	@Transactional
	void changesDoctorOfficeAndReportsMissingOrOccupiedOffices() throws Exception {
		String suffix = UUID.randomUUID().toString();
		Office currentOffice = officeRepository.saveAndFlush(new Office("A4-CURRENT-" + suffix));
		Office targetOffice = officeRepository.saveAndFlush(new Office("A4-TARGET-" + suffix));
		Office occupiedOffice = officeRepository.saveAndFlush(new Office("A4-OCCUPIED-" + suffix));
		Doctor doctor = doctorRepository.saveAndFlush(new Doctor("A4-DOCTOR-" + suffix, currentOffice));
		doctorRepository.saveAndFlush(new Doctor("A4-OTHER-DOCTOR-" + suffix, occupiedOffice));

		mockMvc.perform(patch("/api/doctors/{doctorId}/office", doctor.getDoctorId())
						.param("officeNumber", targetOffice.getRoomNumber()))
				.andExpect(status().isOk())
				.andExpect(content().string("Office changed successfully"));
		assertThat(doctorRepository.findById(doctor.getDoctorId()).orElseThrow().getOffice().getOfficeId())
				.isEqualTo(targetOffice.getOfficeId());

		mockMvc.perform(patch("/api/doctors/{doctorId}/office", doctor.getDoctorId())
						.param("officeNumber", occupiedOffice.getRoomNumber()))
				.andExpect(status().isConflict())
				.andExpect(content().string("The office is already occupied"));
		mockMvc.perform(patch("/api/doctors/{doctorId}/office", doctor.getDoctorId())
						.param("officeNumber", "A4-MISSING-" + suffix))
				.andExpect(status().isNotFound())
				.andExpect(content().string("The office with that number does not exist"));
		mockMvc.perform(patch("/api/doctors/{doctorId}/office", Long.MAX_VALUE)
						.param("officeNumber", targetOffice.getRoomNumber()))
				.andExpect(status().isNotFound())
				.andExpect(content().string("The doctor with that id does not exist"));
	}

	@Test
	@Transactional
	void findsPatientsByLastNameIgnoringCaseAndOrdersByFirstName() {
		String lastName = "QueryLast" + UUID.randomUUID();
		PatientRequest laterName = new PatientRequest();
		laterName.setFirstName("Zara");
		laterName.setLastName(lastName);
		patientService.create(laterName);
		PatientRequest earlierName = new PatientRequest();
		earlierName.setFirstName("Amy");
		earlierName.setLastName(lastName);
		patientService.create(earlierName);
		PatientRequest unrelated = new PatientRequest();
		unrelated.setFirstName("Alex");
		unrelated.setLastName("Other" + UUID.randomUUID());
		patientService.create(unrelated);

		var patients = patientRepository.findByLastNameIgnoreCaseOrderByFirstNameAsc(lastName.toLowerCase(Locale.ROOT));

		assertThat(patients).extracting(Patient::getFirstName).containsExactly("Amy", "Zara");
	}

	@Test
	@Transactional
	void findsAppointmentsByEnumStatusInDateOrder() {
		String suffix = UUID.randomUUID().toString();
		Office office = officeRepository.saveAndFlush(new Office("STATUS-ROOM-" + suffix));
		Doctor doctor = doctorRepository.saveAndFlush(new Doctor("STATUS-DOCTOR-" + suffix, office));
		Patient patient = patientRepository.saveAndFlush(new Patient("STATUS-PATIENT-" + suffix));
		LocalDate earlierDate = LocalDate.of(2034, 4, 1);
		LocalDate laterDate = LocalDate.of(2034, 4, 8);
		appointmentRepository.saveAndFlush(new Appointment(patient, doctor, laterDate, "Later pending", AppointmentStatus.PENDING));
		appointmentRepository.saveAndFlush(new Appointment(patient, doctor, earlierDate, "Earlier pending", AppointmentStatus.PENDING));
		appointmentRepository.saveAndFlush(new Appointment(patient, doctor, earlierDate.plusDays(1), "Completed", AppointmentStatus.COMPLETED));

		var pending = appointmentRepository.findByStatusOrderByDateAsc(AppointmentStatus.PENDING).stream()
				.filter(appointment -> appointment.getPatient().getFullName().equals(patient.getFullName()))
				.toList();

		assertThat(pending).extracting(Appointment::getDate).containsExactly(earlierDate, laterDate);
	}

	@Test
	@Transactional
	void findsAppointmentsBetweenInclusiveDatesInDateOrder() {
		String suffix = UUID.randomUUID().toString();
		Office office = officeRepository.saveAndFlush(new Office("RANGE-ROOM-" + suffix));
		Doctor doctor = doctorRepository.saveAndFlush(new Doctor("RANGE-DOCTOR-" + suffix, office));
		Patient patient = patientRepository.saveAndFlush(new Patient("RANGE-PATIENT-" + suffix));
		LocalDate startDate = LocalDate.of(2035, 5, 10);
		LocalDate endDate = LocalDate.of(2035, 5, 20);
		appointmentRepository.saveAndFlush(new Appointment(patient, doctor, startDate.minusDays(1), "Before range", AppointmentStatus.PENDING));
		appointmentRepository.saveAndFlush(new Appointment(patient, doctor, endDate, "End date", AppointmentStatus.SCHEDULED));
		appointmentRepository.saveAndFlush(new Appointment(patient, doctor, startDate, "Start date", AppointmentStatus.COMPLETED));
		appointmentRepository.saveAndFlush(new Appointment(patient, doctor, startDate.plusDays(4), "Within range", AppointmentStatus.PENDING));
		appointmentRepository.saveAndFlush(new Appointment(patient, doctor, endDate.plusDays(1), "After range", AppointmentStatus.CANCELLED));

		var inRange = appointmentRepository.findByDateBetweenOrderByDateAsc(startDate, endDate).stream()
				.filter(appointment -> appointment.getPatient().getFullName().equals(patient.getFullName()))
				.toList();

		assertThat(inRange).extracting(Appointment::getDate)
				.containsExactly(startDate, startDate.plusDays(4), endDate);
	}

	@Test
	@Transactional
	void findsPendingAppointmentsForDoctorInDateOrder() {
		String suffix = UUID.randomUUID().toString();
		Office office = officeRepository.saveAndFlush(new Office("QUERY-ROOM-" + suffix));
		Doctor doctor = doctorRepository.saveAndFlush(new Doctor("QUERY-DOCTOR-" + suffix, office));
		Office otherOffice = officeRepository.saveAndFlush(new Office("QUERY-ROOM-OTHER-" + suffix));
		Doctor otherDoctor = doctorRepository.saveAndFlush(new Doctor("QUERY-DOCTOR-OTHER-" + suffix, otherOffice));
		Patient patient = patientRepository.saveAndFlush(new Patient("QUERY-PATIENT-" + suffix));

		LocalDate earlierDate = LocalDate.of(2031, 3, 1);
		LocalDate laterDate = LocalDate.of(2031, 3, 10);
		appointmentRepository.saveAndFlush(new Appointment(patient, doctor, laterDate, "Later", AppointmentStatus.PENDING));
		appointmentRepository.saveAndFlush(new Appointment(patient, doctor, earlierDate, "Earlier", AppointmentStatus.PENDING));
		appointmentRepository.saveAndFlush(new Appointment(patient, doctor, LocalDate.of(2031, 2, 1), "Not pending", AppointmentStatus.SCHEDULED));
		appointmentRepository.saveAndFlush(new Appointment(patient, otherDoctor, earlierDate, "Other doctor", AppointmentStatus.PENDING));

		var results = appointmentRepository.findByDoctor_DoctorIdAndStatusOrderByDateAsc(doctor.getDoctorId(), AppointmentStatus.PENDING);

		assertThat(results).extracting(Appointment::getDate).containsExactly(earlierDate, laterDate);
	}

	@Test
	@Transactional
	void findsPastPendingAppointmentsAsPatientDoctorAndDateDtos() {
		String suffix = UUID.randomUUID().toString();
		Office office = officeRepository.saveAndFlush(new Office("PAST-QUERY-ROOM-" + suffix));
		Doctor doctor = doctorRepository.saveAndFlush(new Doctor("PAST-QUERY-DOCTOR-" + suffix, office));
		Patient patient = patientRepository.saveAndFlush(new Patient("PAST-QUERY-PATIENT-" + suffix));
		LocalDate pastDate = LocalDate.now().minusDays(3);
		LocalDate today = LocalDate.now();

		appointmentRepository.saveAndFlush(new Appointment(patient, doctor, pastDate, "Past pending", AppointmentStatus.PENDING));
		appointmentRepository.saveAndFlush(new Appointment(patient, doctor, today, "Today pending", AppointmentStatus.PENDING));
		appointmentRepository.saveAndFlush(new Appointment(patient, doctor, today.plusDays(3), "Future pending", AppointmentStatus.PENDING));
		appointmentRepository.saveAndFlush(new Appointment(patient, doctor, pastDate.minusDays(1), "Past scheduled", AppointmentStatus.SCHEDULED));

		var patientAppointments = appointmentRepository.findPastPendingAppointments(AppointmentStatus.PENDING).stream()
				.filter(result -> result.getPatientName().equals(patient.getFullName()))
				.toList();

		assertThat(patientAppointments).singleElement().satisfies(result -> {
			assertThat(result.getDoctorName()).isEqualTo(doctor.getFullName());
			assertThat(result.getDate()).isEqualTo(pastDate);
		});
	}

	@Test
	@Transactional
	void countsAppointmentsPerDoctorWithBusiestFirstAndIncludesZeroCounts() {
		String suffix = UUID.randomUUID().toString();
		Office firstOffice = officeRepository.saveAndFlush(new Office("COUNT-ROOM-FIRST-" + suffix));
		Office secondOffice = officeRepository.saveAndFlush(new Office("COUNT-ROOM-SECOND-" + suffix));
		Office emptyOffice = officeRepository.saveAndFlush(new Office("COUNT-ROOM-EMPTY-" + suffix));
		Doctor busiestDoctor = doctorRepository.saveAndFlush(new Doctor("COUNT-DOCTOR-A-" + suffix, firstOffice));
		Doctor otherDoctor = doctorRepository.saveAndFlush(new Doctor("COUNT-DOCTOR-B-" + suffix, secondOffice));
		Doctor emptyDoctor = doctorRepository.saveAndFlush(new Doctor("COUNT-DOCTOR-C-" + suffix, emptyOffice));
		Patient patient = patientRepository.saveAndFlush(new Patient("COUNT-PATIENT-" + suffix));
		LocalDate appointmentDate = LocalDate.now();

		appointmentRepository.saveAndFlush(new Appointment(patient, busiestDoctor, appointmentDate, "First", AppointmentStatus.PENDING));
		appointmentRepository.saveAndFlush(new Appointment(patient, busiestDoctor, appointmentDate.plusDays(1), "Second", AppointmentStatus.COMPLETED));
		appointmentRepository.saveAndFlush(new Appointment(patient, otherDoctor, appointmentDate, "Third", AppointmentStatus.SCHEDULED));

		var counts = appointmentRepository.countAppointmentsByDoctor().stream()
				.filter(result -> List.of(busiestDoctor.getDoctorId(), otherDoctor.getDoctorId(), emptyDoctor.getDoctorId())
						.contains(result.getDoctorId()))
				.toList();

		assertThat(counts).extracting(result -> result.getDoctorId())
				.containsExactly(busiestDoctor.getDoctorId(), otherDoctor.getDoctorId(), emptyDoctor.getDoctorId());
		assertThat(counts).extracting(result -> result.getAppointmentCount()).containsExactly(2L, 1L, 0L);
	}

	@Test
	@Transactional
	void findsAppointmentsForDoctorsWithRequestedSpecialization() {
		String suffix = UUID.randomUUID().toString();
		Office matchingOffice = officeRepository.saveAndFlush(new Office("SPECIALTY-ROOM-MATCH-" + suffix));
		Office otherOffice = officeRepository.saveAndFlush(new Office("SPECIALTY-ROOM-OTHER-" + suffix));
		Doctor matchingDoctor = doctorRepository.saveAndFlush(new Doctor("SPECIALTY-DOCTOR-MATCH-" + suffix, matchingOffice));
		Doctor otherDoctor = doctorRepository.saveAndFlush(new Doctor("SPECIALTY-DOCTOR-OTHER-" + suffix, otherOffice));
		Patient matchingPatient = patientRepository.saveAndFlush(new Patient("SPECIALTY-PATIENT-MATCH-" + suffix));
		Patient otherPatient = patientRepository.saveAndFlush(new Patient("SPECIALTY-PATIENT-OTHER-" + suffix));
		Specialization requestedSpecialization = specializationRepository.saveAndFlush(new Specialization("SPECIALTY-REQUESTED-" + suffix));
		Specialization otherSpecialization = specializationRepository.saveAndFlush(new Specialization("SPECIALTY-OTHER-" + suffix));
		doctorSpecializationRepository.saveAndFlush(new DoctorSpecialization(matchingDoctor, requestedSpecialization));
		doctorSpecializationRepository.saveAndFlush(new DoctorSpecialization(otherDoctor, otherSpecialization));

		Appointment matchingAppointment = appointmentRepository.saveAndFlush(new Appointment(
				matchingPatient, matchingDoctor, LocalDate.now(), "Matching specialty", AppointmentStatus.PENDING));
		appointmentRepository.saveAndFlush(new Appointment(
				otherPatient, otherDoctor, LocalDate.now(), "Other specialty", AppointmentStatus.PENDING));

		var results = appointmentRepository.findAppointmentsBySpecializationId(requestedSpecialization.getSpecializationId());

		assertThat(results).extracting(Appointment::getAppointmentId)
				.containsExactly(matchingAppointment.getAppointmentId());
	}

	@Test
	@Transactional
	void pagesDoctorsAppointmentsByDateWithTenPerPage() throws Exception {
		String suffix = UUID.randomUUID().toString();
		Office office = officeRepository.saveAndFlush(new Office("PAGE-ROOM-" + suffix));
		Office otherOffice = officeRepository.saveAndFlush(new Office("PAGE-ROOM-OTHER-" + suffix));
		Doctor doctor = doctorRepository.saveAndFlush(new Doctor("PAGE-DOCTOR-" + suffix, office));
		Doctor otherDoctor = doctorRepository.saveAndFlush(new Doctor("PAGE-DOCTOR-OTHER-" + suffix, otherOffice));
		Patient patient = patientRepository.saveAndFlush(new Patient("PAGE-PATIENT-" + suffix));
		LocalDate firstDate = LocalDate.of(2032, 1, 1);

		for (int day = 0; day < 12; day++) {
			appointmentRepository.saveAndFlush(new Appointment(
					patient, doctor, firstDate.plusDays(day), "Page test " + day, AppointmentStatus.PENDING));
		}
		appointmentRepository.saveAndFlush(new Appointment(
				patient, otherDoctor, firstDate.minusDays(1), "Other doctor", AppointmentStatus.PENDING));

		AppointmentController controller = new AppointmentController(appointmentService);
		var firstPage = controller.getAppointmentsByDoctorPage(doctor.getDoctorId(), 1, 10);
		var secondPage = controller.getAppointmentsByDoctorPage(doctor.getDoctorId(), 2, 10);

		assertThat(firstPage.getTotalElements()).isEqualTo(12);
		assertThat(firstPage.getTotalPages()).isEqualTo(2);
		assertThat(firstPage.getContent()).hasSize(10);
		assertThat(firstPage.getContent().getFirst().getDate()).isEqualTo(firstDate);
		assertThat(firstPage.getContent().getLast().getDate()).isEqualTo(firstDate.plusDays(9));
		assertThat(secondPage.getContent()).extracting(Appointment::getDate)
				.containsExactly(firstDate.plusDays(10), firstDate.plusDays(11));
		mockMvc.perform(get("/api/appointments/doctor/{doctorId}/page", doctor.getDoctorId())
					.param("page", "1")
					.param("size", "10"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.totalPages").value(2))
				.andExpect(jsonPath("$.totalElements").value(12));
	}

	@Test
	@Transactional
	void findsDoctorsBySpecializationNameIgnoringCase() {
		String suffix = UUID.randomUUID().toString();
		Office office = officeRepository.saveAndFlush(new Office("B1-ROOM-" + suffix));
		Doctor doctor = doctorRepository.saveAndFlush(new Doctor("B1-DOCTOR-" + suffix, office));
		Specialization specialization = specializationRepository.saveAndFlush(new Specialization("B1-Surgery-" + suffix));
		doctorSpecializationRepository.saveAndFlush(new DoctorSpecialization(doctor, specialization));

		var doctors = doctorRepository.findBySpecializationNameIgnoreCase(specialization.getName().toLowerCase(Locale.ROOT));

		assertThat(doctors).extracting(Doctor::getDoctorId).containsExactly(doctor.getDoctorId());
	}

	@Test
	@Transactional
	void findsDoctorsWithoutOfficeSortedByLastName() {
		String suffix = UUID.randomUUID().toString();
		DoctorRequest laterLastName = new DoctorRequest();
		laterLastName.setFirstName("Zoe");
		laterLastName.setLastName("Zulu" + suffix);
		Doctor zuluDoctor = doctorService.create(laterLastName);
		DoctorRequest earlierLastName = new DoctorRequest();
		earlierLastName.setFirstName("Amy");
		earlierLastName.setLastName("Able" + suffix);
		Doctor ableDoctor = doctorService.create(earlierLastName);
		Office office = officeRepository.saveAndFlush(new Office("B2-ASSIGNED-ROOM-" + suffix));
		Doctor assignedDoctor = doctorRepository.saveAndFlush(new Doctor("B2-ASSIGNED-DOCTOR-" + suffix, office));

		var unassigned = doctorRepository.findDoctorsWithoutOffice().stream()
				.filter(doctor -> List.of(zuluDoctor.getDoctorId(), ableDoctor.getDoctorId(), assignedDoctor.getDoctorId())
						.contains(doctor.getDoctorId()))
				.toList();

		assertThat(unassigned).extracting(Doctor::getLastName)
				.containsExactly(ableDoctor.getLastName(), zuluDoctor.getLastName());
	}

	@Test
	@Transactional
	void findsSpecializationsWithNoDoctorsUsingEmptyCollection() {
		String suffix = UUID.randomUUID().toString();
		Specialization unoffered = specializationRepository.saveAndFlush(new Specialization("Neurology-" + suffix));
		Specialization offered = specializationRepository.saveAndFlush(new Specialization("Offered-" + suffix));
		Doctor doctor = doctorRepository.saveAndFlush(new Doctor("B3-DOCTOR-" + suffix, null));
		doctorSpecializationRepository.saveAndFlush(new DoctorSpecialization(doctor, offered));

		var unofferedSpecializations = specializationRepository.findUnofferedSpecializations();

		assertThat(unofferedSpecializations).extracting(Specialization::getSpecializationId)
				.contains(unoffered.getSpecializationId())
				.doesNotContain(offered.getSpecializationId());
	}

	@Test
	@Transactional
	void findsDistinctPatientsWithAppointmentsForDoctor() {
		String suffix = UUID.randomUUID().toString();
		Office office = officeRepository.saveAndFlush(new Office("B4-ROOM-" + suffix));
		Office otherOffice = officeRepository.saveAndFlush(new Office("B4-OTHER-ROOM-" + suffix));
		Doctor doctor = doctorRepository.saveAndFlush(new Doctor("B4-DOCTOR-" + suffix, office));
		Doctor otherDoctor = doctorRepository.saveAndFlush(new Doctor("B4-OTHER-DOCTOR-" + suffix, otherOffice));
		Patient firstPatient = patientRepository.saveAndFlush(new Patient("B4-FIRST-PATIENT-" + suffix));
		Patient secondPatient = patientRepository.saveAndFlush(new Patient("B4-SECOND-PATIENT-" + suffix));
		Patient otherDoctorPatient = patientRepository.saveAndFlush(new Patient("B4-OTHER-PATIENT-" + suffix));
		LocalDate firstDate = LocalDate.of(2036, 6, 1);
		appointmentRepository.saveAndFlush(new Appointment(firstPatient, doctor, firstDate, "First visit", AppointmentStatus.PENDING));
		appointmentRepository.saveAndFlush(new Appointment(firstPatient, doctor, firstDate.plusDays(1), "Follow-up", AppointmentStatus.SCHEDULED));
		appointmentRepository.saveAndFlush(new Appointment(secondPatient, doctor, firstDate.plusDays(2), "Second patient", AppointmentStatus.COMPLETED));
		appointmentRepository.saveAndFlush(new Appointment(otherDoctorPatient, otherDoctor, firstDate, "Other doctor", AppointmentStatus.PENDING));

		var patients = patientRepository.findPatientsByDoctorId(doctor.getDoctorId());

		assertThat(patients).extracting(Patient::getPatientId)
				.containsExactlyInAnyOrder(firstPatient.getPatientId(), secondPatient.getPatientId());
	}

	@Test
	@Transactional
	void countsAppointmentsPerStatusAndOmitsStatusesWithNoRows() {
		String suffix = UUID.randomUUID().toString();
		Office office = officeRepository.saveAndFlush(new Office("C1-ROOM-" + suffix));
		Doctor doctor = doctorRepository.saveAndFlush(new Doctor("C1-DOCTOR-" + suffix, office));
		Patient patient = patientRepository.saveAndFlush(new Patient("C1-PATIENT-" + suffix));
		long pendingBefore = appointmentCountForStatus(AppointmentStatus.PENDING);
		long completedBefore = appointmentCountForStatus(AppointmentStatus.COMPLETED);

		appointmentRepository.saveAndFlush(new Appointment(patient, doctor, LocalDate.of(2037, 1, 1), "Pending one", AppointmentStatus.PENDING));
		appointmentRepository.saveAndFlush(new Appointment(patient, doctor, LocalDate.of(2037, 1, 2), "Pending two", AppointmentStatus.PENDING));
		appointmentRepository.saveAndFlush(new Appointment(patient, doctor, LocalDate.of(2037, 1, 3), "Completed", AppointmentStatus.COMPLETED));

		var counts = appointmentRepository.countAppointmentsPerStatus();

		assertThat(appointmentCountForStatus(counts, AppointmentStatus.PENDING)).isEqualTo(pendingBefore + 2);
		assertThat(appointmentCountForStatus(counts, AppointmentStatus.COMPLETED)).isEqualTo(completedBefore + 1);
		assertThat(counts).noneMatch(row -> row[0] == null);
	}

	@Test
	void returnsNoAppointmentsYetWhenNoBusiestOfficeExists() {
		AppointmentService emptyService = mock(AppointmentService.class);
		when(emptyService.getBusiestOffice()).thenReturn(Optional.empty());

		ResponseEntity<?> response = new AppointmentController(emptyService).getBusiestOffice();

		assertThat(response.getStatusCode().value()).isEqualTo(200);
		assertThat(response.getBody()).isEqualTo("No appointments yet");
	}

	@Test
	@Transactional
	void findsFrequentPatientsByMinimumCountMostAppointmentsFirst() {
		String suffix = UUID.randomUUID().toString();
		Office office = officeRepository.saveAndFlush(new Office("C2-ROOM-" + suffix));
		Doctor doctor = doctorRepository.saveAndFlush(new Doctor("C2-DOCTOR-" + suffix, office));
		Patient frequentPatient = patientRepository.saveAndFlush(new Patient("C2-FREQUENT-" + suffix));
		Patient regularPatient = patientRepository.saveAndFlush(new Patient("C2-REGULAR-" + suffix));
		Patient infrequentPatient = patientRepository.saveAndFlush(new Patient("C2-INFREQUENT-" + suffix));
		LocalDate date = LocalDate.of(2037, 2, 1);
		for (int day = 0; day < 3; day++) {
			appointmentRepository.saveAndFlush(new Appointment(frequentPatient, doctor, date.plusDays(day), "Frequent " + day, AppointmentStatus.COMPLETED));
		}
		for (int day = 3; day < 5; day++) {
			appointmentRepository.saveAndFlush(new Appointment(regularPatient, doctor, date.plusDays(day), "Regular " + day, AppointmentStatus.SCHEDULED));
		}
		appointmentRepository.saveAndFlush(new Appointment(infrequentPatient, doctor, date.plusDays(5), "Infrequent", AppointmentStatus.PENDING));

		var frequent = patientRepository.findFrequentPatients(2).stream()
				.filter(patient -> List.of(frequentPatient.getPatientId(), regularPatient.getPatientId(), infrequentPatient.getPatientId())
						.contains(patient.getPatientId()))
				.toList();

		assertThat(frequent).extracting(Patient::getPatientId)
				.containsExactly(frequentPatient.getPatientId(), regularPatient.getPatientId());
	}

	@Test
	@Transactional
	void findsTopOfficeByAppointmentCount() {
		String suffix = UUID.randomUUID().toString();
		Office busiestOffice = officeRepository.saveAndFlush(new Office("C3-ROOM-BUSIEST-" + suffix));
		Office otherOffice = officeRepository.saveAndFlush(new Office("C3-ROOM-OTHER-" + suffix));
		Doctor busiestDoctor = doctorRepository.saveAndFlush(new Doctor("C3-DOCTOR-BUSIEST-" + suffix, busiestOffice));
		Doctor otherDoctor = doctorRepository.saveAndFlush(new Doctor("C3-DOCTOR-OTHER-" + suffix, otherOffice));
		Patient patient = patientRepository.saveAndFlush(new Patient("C3-PATIENT-" + suffix));
		LocalDate date = LocalDate.of(2037, 3, 1);
		for (int day = 0; day < 3; day++) {
			appointmentRepository.saveAndFlush(new Appointment(patient, busiestDoctor, date.plusDays(day), "Busiest " + day, AppointmentStatus.SCHEDULED));
		}
		appointmentRepository.saveAndFlush(new Appointment(patient, otherDoctor, date, "Other office", AppointmentStatus.PENDING));

		var busiest = appointmentService.getBusiestOffice().orElseThrow();

		assertThat(busiest.getOfficeId()).isEqualTo(busiestOffice.getOfficeId());
		assertThat(busiest.getRoomNumber()).isEqualTo(busiestOffice.getRoomNumber());
		assertThat(busiest.getAppointmentCount()).isEqualTo(3L);
	}

	@Test
	@Transactional
	void cancelsDoctorAppointmentsOnDateExceptCompletedOrAlreadyCancelled() {
		String suffix = UUID.randomUUID().toString();
		Office office = officeRepository.saveAndFlush(new Office("C4-ROOM-" + suffix));
		Doctor doctor = doctorRepository.saveAndFlush(new Doctor("C4-DOCTOR-" + suffix, office));
		Patient patient = patientRepository.saveAndFlush(new Patient("C4-PATIENT-" + suffix));
		LocalDate date = LocalDate.of(2037, 4, 1);
		appointmentRepository.saveAndFlush(new Appointment(patient, doctor, date, "Pending", AppointmentStatus.PENDING));
		appointmentRepository.saveAndFlush(new Appointment(patient, doctor, date, "Scheduled", AppointmentStatus.SCHEDULED));
		appointmentRepository.saveAndFlush(new Appointment(patient, doctor, date, "Completed", AppointmentStatus.COMPLETED));
		appointmentRepository.saveAndFlush(new Appointment(patient, doctor, date, "Cancelled", AppointmentStatus.CANCELLED));
		appointmentRepository.saveAndFlush(new Appointment(patient, doctor, date.plusDays(1), "Other date", AppointmentStatus.PENDING));

		String message = appointmentService.cancelAppointmentsForDoctorOnDate(doctor.getDoctorId(), date);
		var appointments = appointmentRepository.findByDoctor_DoctorId(doctor.getDoctorId());

		assertThat(message).isEqualTo("2 appointments cancelled");
		assertThat(appointments).filteredOn(appointment -> appointment.getDate().equals(date))
				.extracting(Appointment::getStatus)
				.containsOnly(AppointmentStatus.CANCELLED, AppointmentStatus.COMPLETED);
		assertThat(appointments).filteredOn(appointment -> appointment.getDate().equals(date.plusDays(1)))
				.extracting(Appointment::getStatus).containsExactly(AppointmentStatus.PENDING);
	}

	@Test
	@Transactional
	void deletesOnlyCancelledAppointmentsBeforeDateAndReturnsCount() {
		String suffix = UUID.randomUUID().toString();
		Office office = officeRepository.saveAndFlush(new Office("D2-ROOM-" + suffix));
		Doctor doctor = doctorRepository.saveAndFlush(new Doctor("D2-DOCTOR-" + suffix, office));
		Patient patient = patientRepository.saveAndFlush(new Patient("D2-PATIENT-" + suffix));
		LocalDate cutoffDate = LocalDate.of(2038, 5, 10);
		appointmentRepository.saveAndFlush(new Appointment(patient, doctor, cutoffDate.minusDays(2), "Old cancelled one", AppointmentStatus.CANCELLED));
		appointmentRepository.saveAndFlush(new Appointment(patient, doctor, cutoffDate.minusDays(1), "Old cancelled two", AppointmentStatus.CANCELLED));
		appointmentRepository.saveAndFlush(new Appointment(patient, doctor, cutoffDate.minusDays(3), "Old completed", AppointmentStatus.COMPLETED));
		appointmentRepository.saveAndFlush(new Appointment(patient, doctor, cutoffDate, "On cutoff", AppointmentStatus.CANCELLED));
		appointmentRepository.saveAndFlush(new Appointment(patient, doctor, cutoffDate.plusDays(1), "After cutoff", AppointmentStatus.CANCELLED));
		long expectedDeleteCount = appointmentRepository.countByStatusAndDateBefore(AppointmentStatus.CANCELLED, cutoffDate);

		String result = appointmentService.deleteOldCancellations(cutoffDate);
		var remaining = appointmentRepository.findByDoctor_DoctorId(doctor.getDoctorId());

		assertThat(result).isEqualTo(expectedDeleteCount + " appointments deleted");
		assertThat(remaining).extracting(Appointment::getReason)
				.containsExactlyInAnyOrder("Old completed", "On cutoff", "After cutoff");
	}

	private long appointmentCountForStatus(AppointmentStatus status) {
		return appointmentCountForStatus(appointmentRepository.countAppointmentsPerStatus(), status);
	}

	private long appointmentCountForStatus(List<Object[]> counts, AppointmentStatus status) {
		return counts.stream()
				.filter(row -> row[0] == status)
				.mapToLong(row -> ((Number) row[1]).longValue())
				.findFirst()
				.orElse(0L);
	}

}
