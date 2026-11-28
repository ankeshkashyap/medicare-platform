package com.medicare.appointment;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.medicare.appointment.client.BillingClient;
import com.medicare.appointment.client.DoctorClient;
import com.medicare.appointment.dto.DoctorDto;
import com.medicare.appointment.dto.InvoiceDto;
import com.medicare.appointment.dto.InvoiceRequest;
import com.medicare.appointment.dto.SlotDto;
import com.medicare.appointment.exception.ApiException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Real controller + service + database, but doctor-service and billing-service are mocked,
 * so the test does not need Eureka or the other services to be running.
 */
@SpringBootTest(properties = {
        "eureka.client.enabled=false",
        "spring.datasource.url=jdbc:h2:mem:appointmenttest;DB_CLOSE_DELAY=-1",
        "spring.datasource.username=sa",
        "spring.datasource.password="
})
@AutoConfigureMockMvc
class AppointmentControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private DoctorClient doctorClient;

    @MockBean
    private BillingClient billingClient;

    private static final String BOOKING = "{\"patientName\":\"Asha\",\"doctorId\":1,\"slotId\":%d,\"reason\":\"Checkup\"}";

    private void stubDoctorAndSlot(long slotId, LocalTime start) {
        DoctorDto doctor = new DoctorDto();
        doctor.setId(1L);
        doctor.setName("Dr. A");
        doctor.setConsultationFee(new BigDecimal("500"));

        SlotDto slot = new SlotDto();
        slot.setId(slotId);
        slot.setDoctorId(1L);
        slot.setSlotDate(LocalDate.of(2031, 3, 3));
        slot.setStartTime(start);
        slot.setEndTime(start.plusMinutes(30));
        slot.setBooked(true);

        when(doctorClient.getDoctor(1L)).thenReturn(doctor);
        when(doctorClient.bookSlot(1L, slotId)).thenReturn(slot);
    }

    @Test
    void bookThenCompleteCreatesInvoice() throws Exception {
        stubDoctorAndSlot(11L, LocalTime.of(9, 0));

        InvoiceDto invoice = new InvoiceDto();
        invoice.setId(55L);
        when(billingClient.createInvoice(any(InvoiceRequest.class))).thenReturn(invoice);

        String response = mockMvc.perform(post("/appointments").contentType(MediaType.APPLICATION_JSON)
                        .header("X-User-Name", "asha")
                        .content(String.format(BOOKING, 11)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("BOOKED"))
                .andExpect(jsonPath("$.doctorName").value("Dr. A"))
                .andReturn().getResponse().getContentAsString();
        long id = objectMapper.readTree(response).get("id").asLong();

        mockMvc.perform(get("/appointments/my").header("X-User-Name", "asha"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].patientName").value("Asha"));

        mockMvc.perform(put("/appointments/" + id + "/complete"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("COMPLETED"))
                .andExpect(jsonPath("$.invoiceId").value(55));

        // a completed appointment cannot be cancelled
        mockMvc.perform(put("/appointments/" + id + "/cancel"))
                .andExpect(status().isConflict());
    }

    @Test
    void bookingFailsWhenSlotIsAlreadyTaken() throws Exception {
        DoctorDto doctor = new DoctorDto();
        doctor.setId(1L);
        doctor.setName("Dr. A");
        when(doctorClient.getDoctor(1L)).thenReturn(doctor);
        when(doctorClient.bookSlot(1L, 22L))
                .thenThrow(new ApiException(HttpStatus.CONFLICT, "Slot is already booked, please choose another slot"));

        mockMvc.perform(post("/appointments").contentType(MediaType.APPLICATION_JSON)
                        .content(String.format(BOOKING, 22)))
                .andExpect(status().isConflict());
    }

    @Test
    void invalidBookingRequestReturns400() throws Exception {
        mockMvc.perform(post("/appointments").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void unknownAppointmentReturns404() throws Exception {
        mockMvc.perform(get("/appointments/999999")).andExpect(status().isNotFound());
    }
}
