package com.railfan.archive.api;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = {
    "app.registration.open=false",
    // its own in-memory database, so it does not reset the other test class's data
    "spring.datasource.url=jdbc:h2:mem:regclosed;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE"
})
@AutoConfigureMockMvc
@ActiveProfiles("local")
class RegistrationClosedTest {

    @Autowired MockMvc mvc;

    @Test
    void registrationIsRefusedWhenClosed() throws Exception {
        mvc.perform(get("/api/auth/config")).andExpect(jsonPath("$.registrationOpen").value(false));
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                .content("{\"username\":\"stranger\",\"email\":\"s@example.com\",\"password\":\"password123\"}"))
            .andExpect(status().isForbidden());
    }
}
