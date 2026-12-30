package com.civicsignal.department;

import com.civicsignal.common.enums.UserRole;
import com.civicsignal.security.jwt.JwtService;
import com.civicsignal.user.User;
import com.civicsignal.user.UserRepository;
import com.civicsignal.user.UserService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class DepartmentControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserService userService;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private DepartmentRepository departmentRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JwtService jwtService;

    @Test
    void adminManagesDepartmentsWhileAuthenticatedUsersCanReadOnly() throws Exception {
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        List<UUID> userIds = new ArrayList<>();
        List<UUID> deptIds = new ArrayList<>();

        try {
            User admin = userService.registerUser(
                    "Dept Admin", "dadmin." + suffix + "@example.com",
                    passwordEncoder.encode("StrongPass1"), null, UserRole.ADMIN
            );
            User citizen = userService.registerUser(
                    "Dept Citizen", "dcit." + suffix + "@example.com",
                    passwordEncoder.encode("StrongPass1"), null, UserRole.CITIZEN
            );
            userIds.addAll(List.of(admin.getId(), citizen.getId()));

            String adminToken = jwtService.generateToken(admin);
            String citizenToken = jwtService.generateToken(citizen);

            // ADMIN creates department (code normalized to uppercase).
            String createBody = """
                    {
                      "name": "Roads %s",
                      "code": "roads_%s",
                      "description": "Road repairs and resurfacing"
                    }
                    """.formatted(suffix, suffix);

            MvcResult createResult = mockMvc.perform(post("/api/departments")
                            .header("Authorization", "Bearer " + adminToken)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(createBody))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.code").value(("ROADS_" + suffix).toUpperCase()))
                    .andExpect(jsonPath("$.active").value(true))
                    .andReturn();

            UUID deptId = UUID.fromString(
                    objectMapper.readTree(createResult.getResponse().getContentAsString()).get("id").asText()
            );
            deptIds.add(deptId);

            // Duplicate department returns 409 Conflict.
            mockMvc.perform(post("/api/departments")
                            .header("Authorization", "Bearer " + adminToken)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(createBody))
                    .andExpect(status().isConflict());

            // Non-admin cannot create, update, deactivate, or activate.
            mockMvc.perform(post("/api/departments")
                            .header("Authorization", "Bearer " + citizenToken)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {"name": "Other %s", "code": "OTH_%s"}
                                    """.formatted(suffix, suffix)))
                    .andExpect(status().isForbidden());

            mockMvc.perform(patch("/api/departments/{id}", deptId)
                            .header("Authorization", "Bearer " + citizenToken)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {"description": "Unauthorized"}
                                    """))
                    .andExpect(status().isForbidden());

            mockMvc.perform(patch("/api/departments/{id}/deactivate", deptId)
                            .header("Authorization", "Bearer " + citizenToken))
                    .andExpect(status().isForbidden());

            // Authenticated citizen can read paginated list, active list, and by ID.
            mockMvc.perform(get("/api/departments")
                            .param("page", "0")
                            .param("size", "5")
                            .header("Authorization", "Bearer " + citizenToken))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.content").isArray())
                    .andExpect(jsonPath("$.size").value(5));

            mockMvc.perform(get("/api/departments/active")
                            .header("Authorization", "Bearer " + citizenToken))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.content").isArray());

            mockMvc.perform(get("/api/departments/{id}", deptId)
                            .header("Authorization", "Bearer " + citizenToken))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.id").value(deptId.toString()));

            // ADMIN updates, deactivates (blocking further edits), then reactivates.
            mockMvc.perform(patch("/api/departments/{id}", deptId)
                            .header("Authorization", "Bearer " + adminToken)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {"description": "Updated road operations"}
                                    """))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.description").value("Updated road operations"));

            mockMvc.perform(patch("/api/departments/{id}/deactivate", deptId)
                            .header("Authorization", "Bearer " + adminToken))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.active").value(false));

            mockMvc.perform(patch("/api/departments/{id}", deptId)
                            .header("Authorization", "Bearer " + adminToken)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {"description": "Should fail while inactive"}
                                    """))
                    .andExpect(status().isConflict());

            mockMvc.perform(patch("/api/departments/{id}/activate", deptId)
                            .header("Authorization", "Bearer " + adminToken))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.active").value(true));
        } finally {
            deptIds.forEach(departmentRepository::deleteById);
            userIds.forEach(userRepository::deleteById);
        }
    }
}
