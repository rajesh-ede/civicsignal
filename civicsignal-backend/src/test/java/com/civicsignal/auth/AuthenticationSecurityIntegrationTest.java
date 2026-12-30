package com.civicsignal.auth;

import com.civicsignal.common.enums.UserRole;
import com.civicsignal.security.jwt.JwtService;
import com.civicsignal.user.User;
import com.civicsignal.user.UserRepository;
import com.civicsignal.user.UserService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Import(AuthenticationSecurityIntegrationTest.TestProtectedEndpointsConfig.class)
class AuthenticationSecurityIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private UserService userService;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JwtService jwtService;

    @TestConfiguration
    static class TestProtectedEndpointsConfig {

        @RestController
        @RequestMapping("/api/test-security")
        static class TestProtectedController {

            @GetMapping("/authenticated")
            public String authenticated() {
                return "ok-authenticated";
            }

            @GetMapping("/admin-only")
            @PreAuthorize("hasRole('ADMIN')")
            public String adminOnly() {
                return "ok-admin";
            }

            @GetMapping("/officer-only")
            @PreAuthorize("hasRole('DEPARTMENT_OFFICER')")
            public String officerOnly() {
                return "ok-officer";
            }
        }
    }

    @Test
    void registersCitizenIgnoresInjectedRoleAndProtectsPasswordHash() throws Exception {
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        String email = "citizen." + suffix + "@example.com";
        List<UUID> createdIds = new ArrayList<>();

        try {
            String body = """
                    {
                      "fullName": "Civic Citizen",
                      "email": "%s",
                      "password": "StrongPassword1",
                      "phoneNumber": "+919876543210",
                      "role": "ADMIN"
                    }
                    """.formatted(email);

            MvcResult result = mockMvc.perform(post("/api/auth/register")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(body))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.tokenType").value("Bearer"))
                    .andExpect(jsonPath("$.accessToken").isNotEmpty())
                    .andExpect(jsonPath("$.role").value("CITIZEN"))
                    .andExpect(jsonPath("$.password").doesNotExist())
                    .andExpect(jsonPath("$.passwordHash").doesNotExist())
                    .andReturn();

            String responseJson = result.getResponse().getContentAsString();
            JsonNode root = objectMapper.readTree(responseJson);
            UUID userId = UUID.fromString(root.get("userId").asText());
            createdIds.add(userId);

            User persisted = userService.findById(userId);
            assertEquals(UserRole.CITIZEN, persisted.getRole());
            assertTrue(passwordEncoder.matches("StrongPassword1", persisted.getPasswordHash()));
            assertFalse(responseJson.contains(persisted.getPasswordHash()));

            // Duplicate email returns 409 Conflict.
            mockMvc.perform(post("/api/auth/register")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(body))
                    .andExpect(status().isConflict())
                    .andExpect(jsonPath("$.status").value(409));

            // Invalid email & weak password return 400 Bad Request.
            mockMvc.perform(post("/api/auth/register")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {
                                      "fullName": "Bad Request",
                                      "email": "not-an-email",
                                      "password": "weak"
                                    }
                                    """))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.status").value(400));
        } finally {
            createdIds.forEach(userRepository::deleteById);
        }
    }

    @Test
    void enforcesAuthenticationJwtValidationAndRoleBasedAuthorization() throws Exception {
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        List<UUID> createdIds = new ArrayList<>();

        try {
            User citizen = userService.registerUser(
                    "Citizen User", "cit." + suffix + "@example.com",
                    passwordEncoder.encode("ValidPass1"), null, UserRole.CITIZEN
            );
            User admin = userService.registerUser(
                    "Admin User", "adm." + suffix + "@example.com",
                    passwordEncoder.encode("ValidPass1"), null, UserRole.ADMIN
            );
            User officer = userService.registerUser(
                    "Officer User", "off." + suffix + "@example.com",
                    passwordEncoder.encode("ValidPass1"), null, UserRole.DEPARTMENT_OFFICER
            );
            User inactive = userService.registerUser(
                    "Inactive User", "ina." + suffix + "@example.com",
                    passwordEncoder.encode("ValidPass1"), null, UserRole.CITIZEN
            );
            userService.deactivateUser(inactive.getId());
            User suspended = userService.registerUser(
                    "Suspended User", "sus." + suffix + "@example.com",
                    passwordEncoder.encode("ValidPass1"), null, UserRole.FIELD_WORKER
            );
            userService.suspendUser(suspended.getId());

            createdIds.addAll(List.of(
                    citizen.getId(), admin.getId(), officer.getId(), inactive.getId(), suspended.getId()
            ));

            // Public health endpoint remains open.
            mockMvc.perform(get("/api/health"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.status").value("UP"));

            // Protected endpoints reject missing and invalid tokens with 401 JSON.
            mockMvc.perform(get("/api/test-security/authenticated"))
                    .andExpect(status().isUnauthorized())
                    .andExpect(jsonPath("$.status").value(401));

            mockMvc.perform(get("/api/test-security/authenticated")
                            .header("Authorization", "Bearer invalid.jwt.token"))
                    .andExpect(status().isUnauthorized())
                    .andExpect(jsonPath("$.status").value(401));

            // Login succeeds for active user and issues valid JWT.
            MvcResult loginResult = mockMvc.perform(post("/api/auth/login")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {
                                      "email": "%s",
                                      "password": "ValidPass1"
                                    }
                                    """.formatted(citizen.getEmail())))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.tokenType").value("Bearer"))
                    .andExpect(jsonPath("$.role").value("CITIZEN"))
                    .andReturn();

            String citizenToken = objectMapper.readTree(loginResult.getResponse().getContentAsString())
                    .get("accessToken").asText();
            String adminToken = jwtService.generateToken(admin);
            String officerToken = jwtService.generateToken(officer);

            // Wrong password, unknown email, inactive, and suspended accounts all rejected with 401.
            mockMvc.perform(post("/api/auth/login")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {"email": "%s", "password": "WrongPassword9"}
                                    """.formatted(citizen.getEmail())))
                    .andExpect(status().isUnauthorized())
                    .andExpect(jsonPath("$.message").value("Invalid email or password"));

            mockMvc.perform(post("/api/auth/login")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {"email": "missing.%s@example.com", "password": "ValidPass1"}
                                    """.formatted(suffix)))
                    .andExpect(status().isUnauthorized())
                    .andExpect(jsonPath("$.message").value("Invalid email or password"));

            mockMvc.perform(post("/api/auth/login")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {"email": "%s", "password": "ValidPass1"}
                                    """.formatted(inactive.getEmail())))
                    .andExpect(status().isUnauthorized());

            mockMvc.perform(post("/api/auth/login")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {"email": "%s", "password": "ValidPass1"}
                                    """.formatted(suspended.getEmail())))
                    .andExpect(status().isUnauthorized());

            // Valid JWT grants access to authenticated endpoint; @PreAuthorize enforces roles.
            mockMvc.perform(get("/api/test-security/authenticated")
                            .header("Authorization", "Bearer " + citizenToken))
                    .andExpect(status().isOk());

            mockMvc.perform(get("/api/test-security/admin-only")
                            .header("Authorization", "Bearer " + citizenToken))
                    .andExpect(status().isForbidden())
                    .andExpect(jsonPath("$.status").value(403));

            mockMvc.perform(get("/api/test-security/admin-only")
                            .header("Authorization", "Bearer " + adminToken))
                    .andExpect(status().isOk());

            mockMvc.perform(get("/api/test-security/officer-only")
                            .header("Authorization", "Bearer " + officerToken))
                    .andExpect(status().isOk());

            mockMvc.perform(get("/api/test-security/officer-only")
                            .header("Authorization", "Bearer " + adminToken))
                    .andExpect(status().isForbidden());
        } finally {
            createdIds.forEach(userRepository::deleteById);
        }
    }
}
