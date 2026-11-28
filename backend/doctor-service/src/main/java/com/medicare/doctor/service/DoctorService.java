package com.medicare.doctor.service;

import com.medicare.doctor.dto.SlotRequest;
import com.medicare.doctor.exception.ApiException;
import com.medicare.doctor.model.Doctor;
import com.medicare.doctor.model.DoctorSlot;
import com.medicare.doctor.repository.DoctorRepository;
import com.medicare.doctor.repository.DoctorSlotRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class DoctorService {

    private final DoctorRepository doctorRepository;
    private final DoctorSlotRepository slotRepository;

    public DoctorService(DoctorRepository doctorRepository, DoctorSlotRepository slotRepository) {
        this.doctorRepository = doctorRepository;
        this.slotRepository = slotRepository;
    }

    // ---------- doctor profile ----------

    public Doctor create(Doctor doctor) {
        doctor.setId(null);
        return doctorRepository.save(doctor);
    }

    public List<Doctor> findAll(String specialization) {
        if (specialization == null || specialization.isBlank()) {
            return doctorRepository.findAll();
        }
        return doctorRepository.findBySpecializationIgnoreCase(specialization.trim());
    }

    public Doctor getById(Long id) {
        return doctorRepository.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Doctor " + id + " not found"));
    }

    public Doctor update(Long id, Doctor updated) {
        Doctor existing = getById(id);
        existing.setName(updated.getName());
        existing.setSpecialization(updated.getSpecialization());
        existing.setFacility(updated.getFacility());
        existing.setConsultationFee(updated.getConsultationFee());
        existing.setExperienceYears(updated.getExperienceYears());
        return doctorRepository.save(existing);
    }

    @Transactional
    public void delete(Long id) {
        getById(id);
        slotRepository.deleteByDoctorId(id);
        doctorRepository.deleteById(id);
    }

    // ---------- schedule / slots ----------

    @Transactional
    public DoctorSlot addSlot(Long doctorId, SlotRequest request) {
        getById(doctorId);

        if (!request.getEndTime().isAfter(request.getStartTime())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "endTime must be after startTime");
        }
        if (request.getSlotDate().isBefore(LocalDate.now())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Cannot create a slot in the past");
        }
        if (slotRepository.existsOverlap(doctorId, request.getSlotDate(),
                request.getStartTime(), request.getEndTime())) {
            throw new ApiException(HttpStatus.CONFLICT, "This slot overlaps with an existing slot of the doctor");
        }

        DoctorSlot slot = new DoctorSlot(doctorId, request.getSlotDate(),
                request.getStartTime(), request.getEndTime());
        return slotRepository.save(slot);
    }

    public List<DoctorSlot> getSlots(Long doctorId, LocalDate date, boolean availableOnly) {
        getById(doctorId);
        return slotRepository.findByDoctorIdOrderBySlotDateAscStartTimeAsc(doctorId).stream()
                .filter(s -> date == null || s.getSlotDate().equals(date))
                .filter(s -> !availableOnly || !s.isBooked())
                .collect(Collectors.toList());
    }

    @Transactional
    public DoctorSlot bookSlot(Long doctorId, Long slotId) {
        DoctorSlot slot = findSlot(doctorId, slotId);
        if (slot.isBooked()) {
            throw new ApiException(HttpStatus.CONFLICT, "Slot is already booked");
        }
        slot.setBooked(true);
        return slotRepository.save(slot);
    }

    @Transactional
    public DoctorSlot releaseSlot(Long doctorId, Long slotId) {
        DoctorSlot slot = findSlot(doctorId, slotId);
        slot.setBooked(false);
        return slotRepository.save(slot);
    }

    private DoctorSlot findSlot(Long doctorId, Long slotId) {
        return slotRepository.findById(slotId)
                .filter(s -> s.getDoctorId().equals(doctorId))
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND,
                        "Slot " + slotId + " not found for doctor " + doctorId));
    }
}
