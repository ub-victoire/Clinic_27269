package com.example.clinic.service;

import com.example.clinic.dto.OfficeRequest;
import com.example.clinic.entity.Office;
import com.example.clinic.exception.ResourceNotFoundException;
import com.example.clinic.repository.DoctorRepository;
import com.example.clinic.repository.OfficeRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class OfficeService {

    private final OfficeRepository officeRepository;
    private final DoctorRepository doctorRepository;

    public OfficeService(OfficeRepository officeRepository, DoctorRepository doctorRepository) {
        this.officeRepository = officeRepository;
        this.doctorRepository = doctorRepository;
    }

    public List<Office> getAll() {
        return officeRepository.findAll();
    }

    public List<Office> getFreeOffices() {
        return officeRepository.findFreeOffices();
    }

    public Office getById(Long id) {
        return officeRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Office not found with id: " + id));
    }

    public Office create(OfficeRequest request) {
        if (request == null || request.getRoomNumber() == null || request.getRoomNumber().isBlank()) {
            throw new IllegalArgumentException("Office room number is required.");
        }

        String roomNumber = request.getRoomNumber().trim();
        if (officeRepository.existsByRoomNumber(roomNumber)) {
            throw new IllegalArgumentException("Office with room number '" + roomNumber + "' already exists.");
        }

        Office office = new Office();
        office.setRoomNumber(roomNumber);
        return officeRepository.save(office);
    }

    public Office update(Long id, OfficeRequest request) {
        Office office = getById(id);

        if (request == null || request.getRoomNumber() == null || request.getRoomNumber().isBlank()) {
            throw new IllegalArgumentException("Office room number is required.");
        }

        office.setRoomNumber(request.getRoomNumber());
        return officeRepository.save(office);
    }

    public void delete(Long id) {
        Office office = getById(id);

        if (doctorRepository.existsByOffice_OfficeId(id)) {
            throw new IllegalStateException(
                    "Cannot delete office with id " + id + " because it is assigned to one or more doctors."
            );
        }

        officeRepository.delete(office);
    }
}
