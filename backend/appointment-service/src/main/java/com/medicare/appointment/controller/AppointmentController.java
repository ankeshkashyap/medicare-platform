package com.medicare.appointment.controller;

import com.medicare.appointment.dto.BookingRequest;
import com.medicare.appointment.model.Appointment;
import com.medicare.appointment.service.AppointmentService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/appointments")
public class AppointmentController {

    private final AppointmentService appointmentService;

    public AppointmentController(AppointmentService appointmentService) {
        this.appointmentService = appointmentService;
    }

    // X-User-Name is added by the api-gateway from the JWT
    @PostMapping
    public ResponseEntity<Appointment> book(@Valid @RequestBody BookingRequest request,
                                            @RequestHeader(value = "X-User-Name", required = false) String username) {
        return ResponseEntity.status(HttpStatus.CREATED).body(appointmentService.book(request, username));
    }

    @GetMapping
    public List<Appointment> list(@RequestParam(required = false) String patientName,
                                  @RequestParam(required = false) Long doctorId) {
        return appointmentService.search(patientName, doctorId);
    }

    // appointments booked by the logged-in user
    @GetMapping("/my")
    public List<Appointment> myAppointments(@RequestHeader(value = "X-User-Name", required = false) String username) {
        return appointmentService.findByBookedBy(username);
    }

    @GetMapping("/{id}")
    public Appointment get(@PathVariable Long id) {
        return appointmentService.getById(id);
    }

    @PutMapping("/{id}/cancel")
    public Appointment cancel(@PathVariable Long id) {
        return appointmentService.cancel(id);
    }

    // creates the invoice through billing-service (gateway allows only ADMIN / DOCTOR)
    @PutMapping("/{id}/complete")
    public Appointment complete(@PathVariable Long id) {
        return appointmentService.complete(id);
    }
}
