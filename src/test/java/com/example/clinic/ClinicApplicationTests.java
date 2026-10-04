package com.example.clinic;

import com.example.clinic.entity.Appointment;
import com.example.clinic.entity.Doctor;
import com.example.clinic.entity.DoctorSpecialization;
import com.example.clinic.entity.Office;
import com.example.clinic.entity.Patient;
import com.example.clinic.entity.Specialization;
import com.example.clinic.repository.AppointmentRepository;
import com.example.clinic.repository.DoctorRepository;
import com.example.clinic.repository.DoctorSpecializationRepository;
import com.example.clinic.repository.OfficeRepository;
import com.example.clinic.repository.PatientRepository;
import com.example.clinic.repository.SpecializationRepository;
import com.example.clinic.service.AppointmentService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
class ClinicApplicationTests {

	@Autowired
	private AppointmentRepository appointmentRepository;

	@Autowired
	private AppointmentService appointmentService;

	@Autowired
	private DoctorRepository doctorRepository;

	@Autowired
	private DoctorSpecializationRepository doctorSpecializationRepository;

	@Autowired
	private OfficeRepository officeRepository;

	@Autowired
	private PatientRepository patientRepository;

	@Autowired
	private SpecializationRepository specializationRepository;

	@Test
	void contextLoads() {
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
		appointmentRepository.saveAndFlush(new Appointment(patient, doctor, laterDate, "Later", "PENDING"));
		appointmentRepository.saveAndFlush(new Appointment(patient, doctor, earlierDate, "Earlier", "PENDING"));
		appointmentRepository.saveAndFlush(new Appointment(patient, doctor, LocalDate.of(2031, 2, 1), "Not pending", "SCHEDULED"));
		appointmentRepository.saveAndFlush(new Appointment(patient, otherDoctor, earlierDate, "Other doctor", "PENDING"));

		var results = appointmentRepository.findByDoctor_DoctorIdAndStatusOrderByDateAsc(doctor.getDoctorId(), "PENDING");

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

		appointmentRepository.saveAndFlush(new Appointment(patient, doctor, pastDate, "Past pending", "PENDING"));
		appointmentRepository.saveAndFlush(new Appointment(patient, doctor, today, "Today pending", "PENDING"));
		appointmentRepository.saveAndFlush(new Appointment(patient, doctor, today.plusDays(3), "Future pending", "PENDING"));
		appointmentRepository.saveAndFlush(new Appointment(patient, doctor, pastDate.minusDays(1), "Past scheduled", "SCHEDULED"));

		var patientAppointments = appointmentRepository.findPastPendingAppointments().stream()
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

		appointmentRepository.saveAndFlush(new Appointment(patient, busiestDoctor, appointmentDate, "First", "PENDING"));
		appointmentRepository.saveAndFlush(new Appointment(patient, busiestDoctor, appointmentDate.plusDays(1), "Second", "COMPLETED"));
		appointmentRepository.saveAndFlush(new Appointment(patient, otherDoctor, appointmentDate, "Third", "SCHEDULED"));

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
				matchingPatient, matchingDoctor, LocalDate.now(), "Matching specialty", "PENDING"));
		appointmentRepository.saveAndFlush(new Appointment(
				otherPatient, otherDoctor, LocalDate.now(), "Other specialty", "PENDING"));

		var results = appointmentRepository.findAppointmentsBySpecializationId(requestedSpecialization.getSpecializationId());

		assertThat(results).extracting(Appointment::getAppointmentId)
				.containsExactly(matchingAppointment.getAppointmentId());
	}

	@Test
	@Transactional
	void pagesDoctorsAppointmentsByDateWithTenPerPage() {
		String suffix = UUID.randomUUID().toString();
		Office office = officeRepository.saveAndFlush(new Office("PAGE-ROOM-" + suffix));
		Office otherOffice = officeRepository.saveAndFlush(new Office("PAGE-ROOM-OTHER-" + suffix));
		Doctor doctor = doctorRepository.saveAndFlush(new Doctor("PAGE-DOCTOR-" + suffix, office));
		Doctor otherDoctor = doctorRepository.saveAndFlush(new Doctor("PAGE-DOCTOR-OTHER-" + suffix, otherOffice));
		Patient patient = patientRepository.saveAndFlush(new Patient("PAGE-PATIENT-" + suffix));
		LocalDate firstDate = LocalDate.of(2032, 1, 1);

		for (int day = 0; day < 12; day++) {
			appointmentRepository.saveAndFlush(new Appointment(
					patient, doctor, firstDate.plusDays(day), "Page test " + day, "PENDING"));
		}
		appointmentRepository.saveAndFlush(new Appointment(
				patient, otherDoctor, firstDate.minusDays(1), "Other doctor", "PENDING"));

		var firstPage = appointmentService.getAppointmentsByDoctorPage(doctor.getDoctorId(), 1, 10);
		var secondPage = appointmentService.getAppointmentsByDoctorPage(doctor.getDoctorId(), 2, 10);

		assertThat(firstPage.getTotalElements()).isEqualTo(12);
		assertThat(firstPage.getTotalPages()).isEqualTo(2);
		assertThat(firstPage.getContent()).hasSize(10);
		assertThat(firstPage.getContent().getFirst().getDate()).isEqualTo(firstDate);
		assertThat(firstPage.getContent().getLast().getDate()).isEqualTo(firstDate.plusDays(9));
		assertThat(secondPage.getContent()).extracting(Appointment::getDate)
				.containsExactly(firstDate.plusDays(10), firstDate.plusDays(11));
	}

}
