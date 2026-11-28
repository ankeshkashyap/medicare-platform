package com.medicare.billing;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "eureka.client.enabled=false",
        "spring.datasource.url=jdbc:h2:mem:billingtest;DB_CLOSE_DELAY=-1",
        "spring.datasource.username=sa",
        "spring.datasource.password="
})
@AutoConfigureMockMvc
class BillingControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    private static final String INVOICE_BODY = "{\"appointmentId\":%d,\"patientName\":\"John\","
            + "\"doctorId\":1,\"doctorName\":\"Dr. A\",\"consultationFee\":500}";

    @Test
    void createInvoiceCalculatesTotalAndCanBePaid() throws Exception {
        String response = mockMvc.perform(post("/billing/invoices").contentType(MediaType.APPLICATION_JSON)
                        .content(String.format(INVOICE_BODY, 101)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.totalAmount").value(577.5))
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andReturn().getResponse().getContentAsString();
        long id = objectMapper.readTree(response).get("id").asLong();

        mockMvc.perform(get("/billing/invoices/appointment/101"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id));

        mockMvc.perform(put("/billing/invoices/" + id + "/pay"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PAID"));

        mockMvc.perform(put("/billing/invoices/" + id + "/pay"))
                .andExpect(status().isConflict());
    }

    @Test
    void sameAppointmentGetsOnlyOneInvoice() throws Exception {
        String first = mockMvc.perform(post("/billing/invoices").contentType(MediaType.APPLICATION_JSON)
                        .content(String.format(INVOICE_BODY, 202)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        String second = mockMvc.perform(post("/billing/invoices").contentType(MediaType.APPLICATION_JSON)
                        .content(String.format(INVOICE_BODY, 202)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();

        long firstId = objectMapper.readTree(first).get("id").asLong();
        long secondId = objectMapper.readTree(second).get("id").asLong();
        org.junit.jupiter.api.Assertions.assertEquals(firstId, secondId);
    }

    @Test
    void invalidInvoiceRequestReturns400() throws Exception {
        mockMvc.perform(post("/billing/invoices").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void unknownInvoiceReturns404() throws Exception {
        mockMvc.perform(get("/billing/invoices/999999")).andExpect(status().isNotFound());
    }
}
