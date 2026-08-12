package org.springframework.samples.petclinic;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(classes = PetClinicApplication.class)
@AutoConfigureMockMvc
class BackendRepairRegressionTests {

    private static final String ADMIN_USERNAME = "admin";
    private static final String ADMIN_PASSWORD = "admin";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void createdOwnerAdminCanAuthenticateWithOriginalPassword() throws Exception {
        String username = "backend-repair-user";
        String originalPassword = "RepairTest47!";
        Map<String, Object> request = Map.of(
            "username", username,
            "password", originalPassword,
            "enabled", true,
            "roles", List.of(Map.of("name", "OWNER_ADMIN"))
        );

        mockMvc.perform(post("/api/users")
                .with(httpBasic(ADMIN_USERNAME, ADMIN_PASSWORD))
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsBytes(request)))
            .andExpect(status().isCreated());

        mockMvc.perform(get("/api/owners")
                .with(httpBasic(username, originalPassword)))
            .andExpect(status().isOk());

        String storedPassword = jdbcTemplate.queryForObject(
            "select password from users where username = ?", String.class, username);
        assertThat(storedPassword)
            .isNotEqualTo(originalPassword)
            .startsWith("{");
    }

    @Test
    void postPetsPersistsTheRequestedExistingOwner() throws Exception {
        Map<String, Object> request = Map.of(
            "name", "BackendRepairMappedPet",
            "birthDate", "2020-01-02",
            "type", Map.of("id", 1, "name", "cat"),
            "ownerId", 1
        );

        MvcResult result = mockMvc.perform(post("/api/pets")
                .with(httpBasic(ADMIN_USERNAME, ADMIN_PASSWORD))
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsBytes(request)))
            .andExpect(status().is2xxSuccessful())
            .andReturn();

        JsonNode created = objectMapper.readTree(result.getResponse().getContentAsByteArray());
        int petId = created.path("id").asInt();
        assertThat(petId).isPositive();

        mockMvc.perform(get("/api/pets/{petId}", petId)
                .with(httpBasic(ADMIN_USERNAME, ADMIN_PASSWORD)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.ownerId").value(1));
    }

    @Test
    void postPetsRejectsUnknownOwnerWithoutCreatingAnOrphan() throws Exception {
        Map<String, Object> request = Map.of(
            "name", "BackendRepairOrphanPet",
            "birthDate", "2020-01-03",
            "type", Map.of("id", 1, "name", "cat"),
            "ownerId", 999999
        );

        mockMvc.perform(post("/api/pets")
                .with(httpBasic(ADMIN_USERNAME, ADMIN_PASSWORD))
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsBytes(request)))
            .andExpect(status().isNotFound());

        mockMvc.perform(get("/api/pets")
                .with(httpBasic(ADMIN_USERNAME, ADMIN_PASSWORD)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[?(@.name == 'BackendRepairOrphanPet')]").isEmpty());
    }
}
