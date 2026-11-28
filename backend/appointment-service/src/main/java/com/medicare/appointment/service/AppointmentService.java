package com.medicare.appointment.service;

import com.medicare.appointment.client.BillingClient;
import com.medicare.appointment.client.DoctorClient;
import com.medicare.appointment.dto.BookingRequest;
import com.medicare.appointment.dto.DoctorDto;
import com.medicare.appointment.dto.InvoiceDto;
import com.medicare.appointment.dto.InvoiceRequest;
import com.medicare.appointment.dto.SlotDto;
import com.medicare.appointment.exception.ApiException;
import com.medicare.appointment.model.Appointment;
import com.medicare.appointment.model.AppointmentStatus;
import com.medicare.appointment.repository.AppointmentRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class AppointmentService {

    private final AppointmentRepository appointmentRepository;
    private final DoctorClient doctorClient;
    private final BillingClient billingClient;

    public AppointmentService(AppointmentRepository appointmentRepository,
                              DoctorClient doctorClient,
                              BillingClient billingClient) {
        this.appointmentRepository = appointmentRepository;
        this.doctorClient = doctorClient;
        this.billingClient = billingClient;
    }

    /**
     * Book: ask doctor-service to reserve the slot (it refuses if the slot is already taken),
     * then save the appointment. If saving fails, the slot is released again.
     */
    public Appointment book(BookingRequest request, String bookedBy) {
        DoctorDto doctor = doctorClient.getDoctor(request.getDoctorId());
        SlotDto slot = doctorClient.bookSlot(request.getDoctorId(), request.getSlotId());

        // the same patient cannot be in two places at the same time
        if (appointmentRepository.existsByPatientNameIgnoreCaseAndAppointmentDateAndStartTimeAndStatus(
                request.getPatientName(), slot.getSlotDate(), slot.getStartTime(), AppointmentStatus.BOOKED)) {
            doctorClient.releaseSlot(request.getDoctorId(), request.getSlotId());
            throw new ApiException(HttpStatus.CONFLICT, "Patient already has an appointment at this date and time");
        }

        Appointment appointment = new Appointment();
        appointment.setPatientName(request.getPatientName());
        appointment.setBookedBy(bookedBy);
        appointment.setDoctorId(doctor.getId());
        appointment.setDoctorName(doctor.getName());
        appointment.setSlotId(slot.getId());
        appointment.setAppointmentDate(slot.getSlotDate());
        appointment.setStartTime(slot.getStartTime());
        appointment.setEndTime(slot.getEndTime());
        appointment.setReason(request.getReason());
        appointment.setStatus(AppointmentStatus.BOOKED);
        appointment.setCreatedAt(LocalDateTime.now());

        try {
            return appointmentRepository.save(appointment);
        } catch (RuntimeException e) {
            doctorClient.releaseSlot(request.getDoctorId(), request.getSlotId());
            throw e;
        }
    }

    public Appointment getById(Long id) {
        return appointmentRepository.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Appointment " + id + " not found"));
    }

    public List<Appointment> search(String patientName, Long doctorId) {
        if (patientName != null && !patientName.isBlank()) {
            return appointmentRepository
                    .findByPatientNameIgnoreCaseOrderByAppointmentDateAscStartTimeAsc(patientName.trim());
        }
        if (doctorId != null) {
            return appointmentRepository.findByDoctorIdOrderByAppointmentDateAscStartTimeAsc(doctorId);
        }
        return appointmentRepository.findAll();
    }

    public List<Appointment> findByBookedBy(String username) {
        return appointmentRepository.findByBookedByOrderByAppointmentDateAscStartTimeAsc(username);
    }

    public Appointment cancel(Long id) {
        Appointment appointment = getById(id);
        if (appointment.getStatus() != AppointmentStatus.BOOKED) {
            throw new ApiException(HttpStatus.CONFLICT, "Only BOOKED appointments can be cancelled");
        }
        doctorClient.releaseSlot(appointment.getDoctorId(), appointment.getSlotId());
        appointment.setStatus(AppointmentStatus.CANCELLED);
        return appointmentRepository.save(appointment);
    }

    /**
     * Complete the consultation: Appointment -> Doctor (get the fee) -> Billing (create the invoice).
     */
    public Appointment complete(Long id) {
        Appointment appointment = getById(id);
        if (appointment.getStatus() != AppointmentStatus.BOOKED) {
            throw new ApiException(HttpStatus.CONFLICT, "Only BOOKED appointments can be completed");
        }

        DoctorDto doctor = doctorClient.getDoctor(appointment.getDoctorId());

        InvoiceRequest invoiceRequest = new InvoiceRequest(appointment.getId(), appointment.getPatientName(),
                doctor.getId(), doctor.getName(), doctor.getConsultationFee());
        InvoiceDto invoice = billingClient.createInvoice(invoiceRequest);

        appointment.setStatus(AppointmentStatus.COMPLETED);
        appointment.setInvoiceId(invoice.getId());
        return appointmentRepository.save(appointment);
    }
}
