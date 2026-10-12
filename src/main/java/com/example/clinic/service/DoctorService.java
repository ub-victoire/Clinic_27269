package com.example.clinic.service;

import com.example.clinic.dto.DoctorRequest;
import com.example.clinic.entity.AppointmentStatus;
import com.example.clinic.entity.Doctor;
import com.example.clinic.entity.Office;
import com.example.clinic.entity.Patient;
import com.example.clinic.exception.ResourceNotFoundException;
import com.example.clinic.repository.DoctorRepository;
import com.example.clinic.repository.OfficeRepository;
import com.example.clinic.repository.PatientRepository;
import org.springframework.stereotype.Service;

import java.util.List;
import java.time.LocalDate;

@Service
public class DoctorService {

    private final DoctorRepository doctorRepository;
    private final OfficeRepository officeRepository;
    private final PatientRepository patientRepository;

    public DoctorService(DoctorRepository doctorRepository, OfficeRepository officeRepository,
                         PatientRepository patientRepository) {
        this.doctorRepository = doctorRepository;
        this.officeRepository = officeRepository;
        this.patientRepository = patientRepository;
    }

    public List<Doctor> getAll() {
        return doctorRepository.findAll();
    }

    public Doctor getById(Long id) {
        return doctorRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Doctor not found with id: " + id));
    }

    public List<Doctor> getBySpecializationName(String specializationName) {
        return doctorRepository.findBySpecializationNameIgnoreCase(specializationName);
    }

    public List<Doctor> getWithoutOffice() {
        return doctorRepository.findDoctorsWithoutOffice();
    }

    public List<Doctor> searchByName(String name) {
        return doctorRepository.searchByName(name);
    }

    public List<Object[]> getWorkload(LocalDate start, LocalDate end) {
        return doctorRepository.findWorkload(AppointmentStatus.COMPLETED, start, end);
    }

    public String changeOffice(Long doctorId, String officeNumber) {
        Doctor doctor = doctorRepository.findById(doctorId).orElse(null);
        if (doctor == null) {
            return "The doctor with that id does not exist";
        }

        Office office = officeRepository.findByRoomNumber(officeNumber).orElse(null);
        if (office == null) {
            return "The office with that number does not exist";
        }
        if (doctorRepository.existsByOffice_OfficeIdAndDoctorIdNot(office.getOfficeId(), doctorId)) {
            return "The office is already occupied";
        }

        doctor.setOffice(office);
        doctorRepository.save(doctor);
        return "Office changed successfully";
    }

    public List<Patient> getPatients(Long doctorId) {
        if (!doctorRepository.existsById(doctorId)) {
            throw new ResourceNotFoundException("The doctor with that id does not exist");
        }
        return patientRepository.findPatientsByDoctorId(doctorId);
    }

    public Doctor create(DoctorRequest request) {
        Doctor doctor = new Doctor();
        applyName(doctor, request);
        String fullName = doctor.getFullName();
        Long officeId = request.getOfficeId();
        boolean duplicate = officeId == null
                ? doctorRepository.existsByFullNameAndOfficeIsNull(fullName)
                : doctorRepository.existsByFullNameAndOffice_OfficeId(fullName, officeId);
        if (duplicate) {
            throw new IllegalArgumentException("Doctor with full name '" + fullName + "' already exists for that office.");
        }

        Office office = officeId == null ? null : officeRepository.findById(officeId)
                .orElseThrow(() -> new ResourceNotFoundException("Office not found with id: " + officeId));
        doctor.setOffice(office);
        return doctorRepository.save(doctor);
    }

    public Doctor update(Long id, DoctorRequest request) {
        Doctor doctor = getById(id);

        applyName(doctor, request);
        Long officeId = request.getOfficeId();
        Office office = officeId == null ? null : officeRepository.findById(officeId)
            .orElseThrow(() -> new ResourceNotFoundException("Office not found with id: " + officeId));
        doctor.setOffice(office);
        return doctorRepository.save(doctor);
    }

    public void delete(Long id) {
        Doctor doctor = getById(id);
        doctorRepository.delete(doctor);
    }

    private void applyName(Doctor doctor, DoctorRequest request) {
        if (request == null) {
            throw new IllegalArgumentException("Doctor name is required.");
        }
        String firstName = request.getFirstName();
        String lastName = request.getLastName();
        if (firstName != null || lastName != null) {
            if (firstName == null || firstName.isBlank() || lastName == null || lastName.isBlank()) {
                throw new IllegalArgumentException("Both firstName and lastName are required.");
            }
            doctor.setNameParts(firstName, lastName);
        } else if (request.getFullName() != null && !request.getFullName().isBlank()) {
            doctor.setFullName(request.getFullName());
        } else {
            throw new IllegalArgumentException("Doctor fullName or both firstName and lastName are required.");
        }
    }
}
