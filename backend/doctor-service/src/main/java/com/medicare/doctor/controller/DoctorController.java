package com.medicare.doctor.controller;

import com.medicare.doctor.dto.SlotRequest;
import com.medicare.doctor.model.Doctor;
import com.medicare.doctor.model.DoctorSlot;
import com.medicare.doctor.service.DoctorService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/doctors")
public class DoctorController {

    private final DoctorService doctorService;

    @Value("${server.port}")
    private String port;

    public DoctorController(DoctorService doctorService) {
        this.doctorService = doctorService;
    }

    // ---------- doctor profile ----------

    @PostMapping
    public ResponseEntity<Doctor> create(@Valid @RequestBody Doctor doctor) {
        return ResponseEntity.status(HttpStatus.CREATED).body(doctorService.create(doctor));
    }

    @GetMapping
    public List<Doctor> list(@RequestParam(required = false) String specialization) {
        return doctorService.findAll(specialization);
    }

    @GetMapping("/{id}")
    public Doctor get(@PathVariable Long id) {
        return doctorService.getById(id);
    }

    @PutMapping("/{id}")
    public Doctor update(@PathVariable Long id, @Valid @RequestBody Doctor doctor) {
        return doctorService.update(id, doctor);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        doctorService.delete(id);
        return ResponseEntity.noContent().build();
    }

    // ---------- schedule / slots ----------

    @PostMapping("/{id}/slots")
    public ResponseEntity<DoctorSlot> addSlot(@PathVariable Long id, @Valid @RequestBody SlotRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(doctorService.addSlot(id, request));
    }

    @GetMapping("/{id}/slots")
    public List<DoctorSlot> slots(@PathVariable Long id,
                                  @RequestParam(required = false)
                                  @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
                                  @RequestParam(defaultValue = "false") boolean availableOnly) {
        return doctorService.getSlots(id, date, availableOnly);
    }

    // used by appointment-service
    @PutMapping("/{id}/slots/{slotId}/book")
    public DoctorSlot bookSlot(@PathVariable Long id, @PathVariable Long slotId) {
        return doctorService.bookSlot(id, slotId);
    }

    // used by appointment-service when an appointment is cancelled
    @PutMapping("/{id}/slots/{slotId}/release")
    public DoctorSlot releaseSlot(@PathVariable Long id, @PathVariable Long slotId) {
        return doctorService.releaseSlot(id, slotId);
    }

    // shows which running instance answered - handy to demonstrate load balancing
    @GetMapping("/whoami")
    public Map<String, String> whoami() {
        return Map.of("service", "doctor-service", "port", port);
    }
}
