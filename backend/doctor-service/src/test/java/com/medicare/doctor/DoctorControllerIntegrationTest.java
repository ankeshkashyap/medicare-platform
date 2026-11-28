package com.medicare.doctor;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "eureka.client.enabled=false",
        "spring.datasource.url=jdbc:h2:mem:doctortest;DB_CLOSE_DELAY=-1",
        "spring.datasource.username=sa",
        "spring.datasource.password="
})
@AutoConfigureMockMvc
class DoctorControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    private long createDoctor() throws Exception {
        String body = "{\"name\":\"Dr. Test\",\"specialization\":\"Neurology\","
                + "\"facility\":\"Test Hospital\",\"consultationFee\":700}";
        String response = mockMvc.perform(post("/doctors").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("Dr. Test"))
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(response).get("id").asLong();
    }

    private String slotJson(LocalDate date, String start, String end) {
        return "{\"slotDate\":\"" + date + "\",\"startTime\":\"" + start + "\",\"endTime\":\"" + end + "\"}";
    }

    @Test
    void createAndFetchDoctor() throws Exception {
        long id = createDoctor();

        mockMvc.perform(get("/doctors/" + id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.specialization").value("Neurology"));
    }

    @Test
    void unknownDoctorReturns404() throws Exception {
        mockMvc.perform(get("/doctors/999999")).andExpect(status().isNotFound());
    }

    @Test
    void invalidDoctorReturns400() throws Exception {
        mockMvc.perform(post("/doctors").contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void overlappingSlotsAreRejected() throws Exception {
        long id = createDoctor();
        LocalDate date = LocalDate.now().plusDays(5);

        mockMvc.perform(post("/doctors/" + id + "/slots").contentType(MediaType.APPLICATION_JSON)
                        .content(slotJson(date, "09:00", "09:30")))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/doctors/" + id + "/slots").contentType(MediaType.APPLICATION_JSON)
                        .content(slotJson(date, "09:15", "09:45")))
                .andExpect(status().isConflict());
    }

    @Test
    void slotCanBeBookedOnlyOnce() throws Exception {
        long id = createDoctor();
        String slotResponse = mockMvc.perform(post("/doctors/" + id + "/slots")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(slotJson(LocalDate.now().plusDays(6), "11:00", "11:30")))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        long slotId = objectMapper.readTree(slotResponse).get("id").asLong();

        mockMvc.perform(put("/doctors/" + id + "/slots/" + slotId + "/book"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.booked").value(true));

        mockMvc.perform(put("/doctors/" + id + "/slots/" + slotId + "/book"))
                .andExpect(status().isConflict());

        mockMvc.perform(put("/doctors/" + id + "/slots/" + slotId + "/release"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.booked").value(false));
    }
}
