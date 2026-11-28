package com.medicare.appointment;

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
import com.medicare.appointment.service.AppointmentService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AppointmentServiceTest {

    @Mock
    private AppointmentRepository appointmentRepository;

    @Mock
    private DoctorClient doctorClient;

    @Mock
    private BillingClient billingClient;

    private AppointmentService appointmentService;

    @BeforeEach
    void setUp() {
        appointmentService = new AppointmentService(appointmentRepository, doctorClient, billingClient);
    }

    private DoctorDto doctor() {
        DoctorDto doctor = new DoctorDto();
        doctor.setId(1L);
        doctor.setName("Dr. A");
        doctor.setConsultationFee(new BigDecimal("500"));
        return doctor;
    }

    private SlotDto slot() {
        SlotDto slot = new SlotDto();
        slot.setId(5L);
        slot.setDoctorId(1L);
        slot.setSlotDate(LocalDate.of(2030, 1, 1));
        slot.setStartTime(LocalTime.of(9, 0));
        slot.setEndTime(LocalTime.of(9, 30));
        slot.setBooked(true);
        return slot;
    }

    private BookingRequest bookingRequest() {
        BookingRequest request = new BookingRequest();
        request.setPatientName("John");
        request.setDoctorId(1L);
        request.setSlotId(5L);
        request.setReason("Chest pain");
        return request;
    }

    @Test
    void bookingSavesAppointmentWithSlotDetails() {
        when(doctorClient.getDoctor(1L)).thenReturn(doctor());
        when(doctorClient.bookSlot(1L, 5L)).thenReturn(slot());
        when(appointmentRepository.existsByPatientNameIgnoreCaseAndAppointmentDateAndStartTimeAndStatus(
                anyString(), any(LocalDate.class), any(LocalTime.class), any(AppointmentStatus.class)))
                .thenReturn(false);
        when(appointmentRepository.save(any(Appointment.class))).thenAnswer(inv -> inv.getArgument(0));

        Appointment result = appointmentService.book(bookingRequest(), "john");

        assertEquals(AppointmentStatus.BOOKED, result.getStatus());
        assertEquals("Dr. A", result.getDoctorName());
        assertEquals(LocalDate.of(2030, 1, 1), result.getAppointmentDate());
        assertEquals("john", result.getBookedBy());
    }

    @Test
    void patientDoubleBookingReleasesTheSlotAndFails() {
        when(doctorClient.getDoctor(1L)).thenReturn(doctor());
        when(doctorClient.bookSlot(1L, 5L)).thenReturn(slot());
        when(appointmentRepository.existsByPatientNameIgnoreCaseAndAppointmentDateAndStartTimeAndStatus(
                anyString(), any(LocalDate.class), any(LocalTime.class), any(AppointmentStatus.class)))
                .thenReturn(true);

        ApiException ex = assertThrows(ApiException.class, () -> appointmentService.book(bookingRequest(), "john"));

        assertEquals(HttpStatus.CONFLICT, ex.getStatus());
        verify(doctorClient).releaseSlot(1L, 5L);
        verify(appointmentRepository, never()).save(any(Appointment.class));
    }

    @Test
    void completingAppointmentCreatesInvoiceThroughBilling() {
        Appointment appointment = new Appointment();
        appointment.setId(9L);
        appointment.setPatientName("John");
        appointment.setDoctorId(1L);
        appointment.setStatus(AppointmentStatus.BOOKED);

        InvoiceDto invoice = new InvoiceDto();
        invoice.setId(77L);

        when(appointmentRepository.findById(9L)).thenReturn(Optional.of(appointment));
        when(doctorClient.getDoctor(1L)).thenReturn(doctor());
        when(billingClient.createInvoice(any(InvoiceRequest.class))).thenReturn(invoice);
        when(appointmentRepository.save(any(Appointment.class))).thenAnswer(inv -> inv.getArgument(0));

        Appointment result = appointmentService.complete(9L);

        assertEquals(AppointmentStatus.COMPLETED, result.getStatus());
        assertEquals(77L, result.getInvoiceId());

        ArgumentCaptor<InvoiceRequest> captor = ArgumentCaptor.forClass(InvoiceRequest.class);
        verify(billingClient).createInvoice(captor.capture());
        assertEquals(0, new BigDecimal("500").compareTo(captor.getValue().getConsultationFee()));
        assertEquals(9L, captor.getValue().getAppointmentId());
    }

    @Test
    void cancellingReleasesTheDoctorSlot() {
        Appointment appointment = new Appointment();
        appointment.setId(9L);
        appointment.setDoctorId(1L);
        appointment.setSlotId(5L);
        appointment.setStatus(AppointmentStatus.BOOKED);

        when(appointmentRepository.findById(9L)).thenReturn(Optional.of(appointment));
        when(appointmentRepository.save(any(Appointment.class))).thenAnswer(inv -> inv.getArgument(0));

        Appointment result = appointmentService.cancel(9L);

        assertEquals(AppointmentStatus.CANCELLED, result.getStatus());
        verify(doctorClient).releaseSlot(1L, 5L);
    }

    @Test
    void completedAppointmentCannotBeCancelled() {
        Appointment appointment = new Appointment();
        appointment.setId(9L);
        appointment.setStatus(AppointmentStatus.COMPLETED);
        when(appointmentRepository.findById(9L)).thenReturn(Optional.of(appointment));

        ApiException ex = assertThrows(ApiException.class, () -> appointmentService.cancel(9L));

        assertEquals(HttpStatus.CONFLICT, ex.getStatus());
    }
}
