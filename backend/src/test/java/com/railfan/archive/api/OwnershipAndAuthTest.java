package com.railfan.archive.api;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * End-to-end checks on the in-memory H2 database (local profile):
 * tags and collections are private, lockout returns 429, internals are not public.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("local")
class OwnershipAndAuthTest {

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;

    private String register(String name) throws Exception {
        String body = """
            {"username":"%s","email":"%s@example.com","password":"password123"}""".formatted(name, name);
        String res = mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content(body))
            .andExpect(status().isOk())
            .andReturn().getResponse().getContentAsString();
        return "Bearer " + json.readTree(res).get("accessToken").asText();
    }

    private long createId(String token, String url, String body) throws Exception {
        String res = mvc.perform(post(url).header("Authorization", token)
                .contentType(MediaType.APPLICATION_JSON).content(body))
            .andExpect(status().isCreated())
            .andReturn().getResponse().getContentAsString();
        return json.readTree(res).get("id").asLong();
    }

    @Test
    void usersCannotSeeOrChangeEachOthersTagsAndCollections() throws Exception {
        String a = register("ownera");
        String b = register("ownerb");

        long tagId = createId(a, "/api/tags", "{\"name\":\"wap7\"}");
        long colId = createId(a, "/api/collections", "{\"name\":\"Ghat sections\"}");

        // B does not see A's tag in lists or autocomplete
        String bTags = mvc.perform(get("/api/tags").header("Authorization", b))
            .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        for (JsonNode t : json.readTree(bTags)) {
            if (t.get("id").asLong() == tagId) throw new AssertionError("B can see A's tag");
        }
        mvc.perform(get("/api/tags/autocomplete").param("q", "wa").header("Authorization", b))
            .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(0));
        mvc.perform(get("/api/tags/autocomplete").param("q", "wa").header("Authorization", a))
            .andExpect(status().isOk()).andExpect(jsonPath("$[0].name").value("wap7"));

        // B cannot read, rename or delete A's rows by ID
        mvc.perform(put("/api/tags/" + tagId).header("Authorization", b)
                .contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"hacked\"}"))
            .andExpect(status().isBadRequest());
        mvc.perform(delete("/api/tags/" + tagId).header("Authorization", b))
            .andExpect(status().isBadRequest());
        mvc.perform(get("/api/collections/" + colId).header("Authorization", b))
            .andExpect(status().isBadRequest());
        mvc.perform(get("/api/collections/" + colId + "/videos").header("Authorization", b))
            .andExpect(status().isBadRequest());
        mvc.perform(put("/api/collections/" + colId).header("Authorization", b)
                .contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"hacked\"}"))
            .andExpect(status().isBadRequest());
        mvc.perform(delete("/api/collections/" + colId).header("Authorization", b))
            .andExpect(status().isBadRequest());

        // Both can use the same names, and each new user got the default collections
        createId(b, "/api/tags", "{\"name\":\"wap7\"}");
        createId(b, "/api/collections", "{\"name\":\"Ghat sections\"}");
        mvc.perform(get("/api/collections").header("Authorization", b))
            .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(7));

        // A's rows are untouched
        mvc.perform(get("/api/collections/" + colId).header("Authorization", a))
            .andExpect(status().isOk()).andExpect(jsonPath("$.name").value("Ghat sections"));
    }

    @Test
    void repeatedWrongPasswordsGive429ButOnlyForThatAddress() throws Exception {
        register("lockme");
        String wrong = "{\"username\":\"lockme\",\"password\":\"wrong-password\"}";
        for (int i = 0; i < 5; i++) {
            mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content(wrong))
                .andExpect(status().isUnauthorized());
        }
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content(wrong))
            .andExpect(status().isTooManyRequests());

        String right = "{\"username\":\"lockme\",\"password\":\"password123\"}";
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content(right)
                .with(r -> { r.setRemoteAddr("10.9.8.7"); return r; }))
            .andExpect(status().isOk());
    }

    @Test
    void internalsAreNotPublic() throws Exception {
        mvc.perform(get("/actuator/health")).andExpect(status().isOk());
        mvc.perform(get("/actuator/prometheus")).andExpect(status().isUnauthorized());
        mvc.perform(get("/actuator/metrics")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/auth/config")).andExpect(jsonPath("$.registrationOpen").value(true));
    }
}
