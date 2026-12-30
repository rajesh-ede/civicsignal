package com.civicsignal.user;

import com.civicsignal.common.enums.AccountStatus;
import com.civicsignal.common.enums.UserRole;
import com.civicsignal.security.jwt.JwtService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class UserControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserService userService;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JwtService jwtService;

    @Test
    void adminCanManageUsersWhileNonAdminsAreForbiddenAndHashesNeverLeak() throws Exception {
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        List<UUID> createdIds = new ArrayList<>();

        try {
            User admin = userService.registerUser(
                    "Admin User", "admin." + suffix + "@example.com",
                    passwordEncoder.encode("StrongPass1"), null, UserRole.ADMIN
            );
            User citizen = userService.registerUser(
                    "Citizen User", "citizen." + suffix + "@example.com",
                    passwordEncoder.encode("StrongPass1"), "+919876543210", UserRole.CITIZEN
            );
            createdIds.addAll(List.of(admin.getId(), citizen.getId()));

            String adminToken = jwtService.generateToken(admin);
            String citizenToken = jwtService.generateToken(citizen);

            // ADMIN lists users with pagination & filtering; no passwordHash in JSON.
            mockMvc.perform(get("/api/users")
                            .param("role", "CITIZEN")
                            .param("status", "ACTIVE")
                            .param("page", "0")
                            .param("size", "10")
                            .header("Authorization", "Bearer " + adminToken))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.content").isArray())
                    .andExpect(content().string(not(containsString("passwordHash"))))
                    .andExpect(content().string(not(containsString(citizen.getPasswordHash()))));

            // ADMIN retrieves user by UUID.
            mockMvc.perform(get("/api/users/{id}", citizen.getId())
                            .header("Authorization", "Bearer " + adminToken))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.id").value(citizen.getId().toString()))
                    .andExpect(jsonPath("$.email").value(citizen.getEmail()))
                    .andExpect(jsonPath("$.passwordHash").doesNotExist());

            // Invalid UUID path returns 400 Bad Request.
            mockMvc.perform(get("/api/users/not-a-uuid")
                            .header("Authorization", "Bearer " + adminToken))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.status").value(400));

            // ACTIVE CITIZEN cannot list users, read another user, change roles, or change status.
            mockMvc.perform(get("/api/users")
                            .header("Authorization", "Bearer " + citizenToken))
                    .andExpect(status().isForbidden());

            mockMvc.perform(get("/api/users/{id}", admin.getId())
                            .header("Authorization", "Bearer " + citizenToken))
                    .andExpect(status().isForbidden());

            mockMvc.perform(patch("/api/users/{id}/role", citizen.getId())
                            .header("Authorization", "Bearer " + citizenToken)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {"role": "ADMIN"}
                                    """))
                    .andExpect(status().isForbidden());

            mockMvc.perform(patch("/api/users/{id}/status", admin.getId())
                            .header("Authorization", "Bearer " + citizenToken)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {"status": "INACTIVE"}
                                    """))
                    .andExpect(status().isForbidden());

            // ADMIN changes role and status.
            mockMvc.perform(patch("/api/users/{id}/role", citizen.getId())
                            .header("Authorization", "Bearer " + adminToken)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {"role": "FIELD_WORKER"}
                                    """))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.role").value("FIELD_WORKER"));

            mockMvc.perform(patch("/api/users/{id}/status", citizen.getId())
                            .header("Authorization", "Bearer " + adminToken)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {"status": "SUSPENDED"}
                                    """))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.status").value("SUSPENDED"));

            assertEquals(AccountStatus.SUSPENDED, userService.findById(citizen.getId()).getStatus());

            // Once suspended, previously issued valid JWT is immediately rejected with 401.
            mockMvc.perform(get("/api/users/me")
                            .header("Authorization", "Bearer " + citizenToken))
                    .andExpect(status().isUnauthorized())
                    .andExpect(jsonPath("$.status").value(401));
        } finally {
            createdIds.forEach(userRepository::deleteById);
        }
    }

    @Test
    void authenticatedUserCanViewAndUpdateOwnProfileWithoutEscalatingRole() throws Exception {
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        List<UUID> createdIds = new ArrayList<>();

        try {
            User citizen = userService.registerUser(
                    "Self Citizen", "self." + suffix + "@example.com",
                    passwordEncoder.encode("StrongPass1"), null, UserRole.CITIZEN
            );
            createdIds.add(citizen.getId());
            String citizenToken = jwtService.generateToken(citizen);

            // Unauthenticated rejected.
            mockMvc.perform(get("/api/users/me"))
                    .andExpect(status().isUnauthorized());

            // Reads own profile without passwordHash.
            mockMvc.perform(get("/api/users/me")
                            .header("Authorization", "Bearer " + citizenToken))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.id").value(citizen.getId().toString()))
                    .andExpect(jsonPath("$.role").value("CITIZEN"))
                    .andExpect(jsonPath("$.passwordHash").doesNotExist());

            // Self-update ignores any injected role/status/id fields.
            String newEmail = "updated." + suffix + "@example.com";
            mockMvc.perform(patch("/api/users/me")
                            .header("Authorization", "Bearer " + citizenToken)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {
                                      "id": "%s",
                                      "fullName": "Updated Citizen",
                                      "email": "%s",
                                      "phoneNumber": "+911122334455",
                                      "role": "ADMIN",
                                      "status": "SUSPENDED"
                                    }
                                    """.formatted(UUID.randomUUID(), newEmail)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.id").value(citizen.getId().toString()))
                    .andExpect(jsonPath("$.fullName").value("Updated Citizen"))
                    .andExpect(jsonPath("$.email").value(newEmail))
                    .andExpect(jsonPath("$.role").value("CITIZEN"))
                    .andExpect(jsonPath("$.status").value("ACTIVE"));

            User reloaded = userService.findById(citizen.getId());
            assertEquals(UserRole.CITIZEN, reloaded.getRole());
            assertEquals(AccountStatus.ACTIVE, reloaded.getStatus());
        } finally {
            createdIds.forEach(userRepository::deleteById);
        }
    }
}
