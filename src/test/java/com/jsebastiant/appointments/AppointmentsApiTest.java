package com.jsebastiant.appointments;

import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

/** End-to-end tests through HTTP, the service layer, Flyway migrations and a real SQL database. */
@SpringBootTest
@AutoConfigureMockMvc
@Import(FixedClockConfig.class)
class AppointmentsApiTest {

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;

    private long createPatient(String email) throws Exception {
        String body = """
                {"fullName": "Ana Gomez", "email": "%s", "phone": "+1 813 555 0100"}
                """.formatted(email);
        String response = mvc.perform(post("/api/patients").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return json.readTree(response).get("id").asLong();
    }

    private String booking(long patientId, long doctorId, String start) {
        return """
                {"patientId": %d, "doctorId": %d, "startTime": "%s", "durationMinutes": 30, "reason": "Checkup"}
                """.formatted(patientId, doctorId, start);
    }

    @Test
    void seededDoctorsAreListed() throws Exception {
        mvc.perform(get("/api/doctors").param("specialty", "cardiology"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].fullName").value("Dr. James Carter"));
    }

    @Test
    void bookingFlowWorksEndToEnd() throws Exception {
        long patientId = createPatient("flow@example.com");

        String created = mvc.perform(post("/api/appointments").contentType(MediaType.APPLICATION_JSON)
                        .content(booking(patientId, 1, "2030-01-15T10:00:00")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("SCHEDULED"))
                .andExpect(jsonPath("$.endTime").value("2030-01-15T10:30:00"))
                .andReturn().getResponse().getContentAsString();
        JsonNode appointment = json.readTree(created);

        mvc.perform(get("/api/doctors/1/availability").param("date", "2030-01-15"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.freeSlots", not(hasItem("2030-01-15T10:00:00"))))
                .andExpect(jsonPath("$.freeSlots", hasItem("2030-01-15T10:30:00")));

        mvc.perform(patch("/api/appointments/{id}/cancel", appointment.get("id").asLong()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELLED"));

        mvc.perform(get("/api/doctors/1/availability").param("date", "2030-01-15"))
                .andExpect(jsonPath("$.freeSlots", hasItem("2030-01-15T10:00:00")));
    }

    @Test
    void doubleBookingReturnsConflict() throws Exception {
        long first = createPatient("first@example.com");
        long second = createPatient("second@example.com");

        mvc.perform(post("/api/appointments").contentType(MediaType.APPLICATION_JSON)
                        .content(booking(first, 2, "2030-01-16T11:00:00")))
                .andExpect(status().isCreated());

        mvc.perform(post("/api/appointments").contentType(MediaType.APPLICATION_JSON)
                        .content(booking(second, 2, "2030-01-16T11:15:00")))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.title").value("Scheduling conflict"));
    }

    @Test
    void outsideClinicHoursReturnsUnprocessable() throws Exception {
        long patientId = createPatient("late@example.com");

        mvc.perform(post("/api/appointments").contentType(MediaType.APPLICATION_JSON)
                        .content(booking(patientId, 1, "2030-01-15T19:00:00")))
                .andExpect(status().isUnprocessableEntity());
    }

    @Test
    void invalidPayloadReturnsBadRequest() throws Exception {
        mvc.perform(post("/api/patients").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fullName\": \"\", \"email\": \"not-an-email\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void unknownPatientReturnsNotFound() throws Exception {
        mvc.perform(get("/api/patients/9999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Patient 9999 was not found"));
    }

    @Test
    void duplicateEmailReturnsConflict() throws Exception {
        createPatient("dup@example.com");

        mvc.perform(post("/api/patients").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fullName\": \"Other\", \"email\": \"DUP@example.com\"}"))
                .andExpect(status().isConflict());
    }
}
