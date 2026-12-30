package com.civicsignal.security;

import com.civicsignal.common.enums.UserRole;
import com.civicsignal.security.jwt.JwtProperties;
import com.civicsignal.security.jwt.JwtService;
import com.civicsignal.user.User;
import com.civicsignal.user.UserRepository;
import com.civicsignal.user.UserService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Import;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Import(LiveAccountStatusSecurityIntegrationTest.TestRoleEndpointsConfig.class)
class LiveAccountStatusSecurityIntegrationTest {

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

    @Autowired
    private JwtEncoder jwtEncoder;

    @Autowired
    private JwtProperties jwtProperties;

    @TestConfiguration
    static class TestRoleEndpointsConfig {

        @RestController
        @RequestMapping("/api/test-live-auth")
        static class TestRoleController {

            @GetMapping("/citizen-only")
            @PreAuthorize("hasRole('CITIZEN')")
            public String citizenOnly() {
                return "ok-citizen";
            }

            @GetMapping("/admin-only")
            @PreAuthorize("hasRole('ADMIN')")
            public String adminOnly() {
                return "ok-admin";
            }
        }
    }

    @Test
    void enforcesLiveAccountStatusOnEveryAuthenticatedRequest() throws Exception {
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        User user = null;
        boolean deleted = false;

        try {
            user = userService.registerUser(
                    "Live Status User",
                    "live." + suffix + "@example.com",
                    passwordEncoder.encode("StrongPass1"),
                    null,
                    UserRole.CITIZEN
            );
            String token = jwtService.generateToken(user);

            // ACTIVE user succeeds.
            mockMvc.perform(get("/api/users/me")
                            .header("Authorization", "Bearer " + token))
                    .andExpect(status().isOk());

            // Suspend user -> existing valid JWT immediately rejected with 401.
            userService.suspendUser(user.getId());
            mockMvc.perform(get("/api/users/me")
                            .header("Authorization", "Bearer " + token))
                    .andExpect(status().isUnauthorized())
                    .andExpect(jsonPath("$.status").value(401));

            // Reactivate user -> valid unexpired JWT works again.
            userService.activateUser(user.getId());
            mockMvc.perform(get("/api/users/me")
                            .header("Authorization", "Bearer " + token))
                    .andExpect(status().isOk());

            // Deactivate user -> existing valid JWT immediately rejected with 401.
            userService.deactivateUser(user.getId());
            mockMvc.perform(get("/api/users/me")
                            .header("Authorization", "Bearer " + token))
                    .andExpect(status().isUnauthorized())
                    .andExpect(jsonPath("$.status").value(401));

            // Delete user -> existing valid JWT immediately rejected with 401.
            userRepository.deleteById(user.getId());
            deleted = true;
            mockMvc.perform(get("/api/users/me")
                            .header("Authorization", "Bearer " + token))
                    .andExpect(status().isUnauthorized())
                    .andExpect(jsonPath("$.status").value(401));
        } finally {
            if (user != null && !deleted) {
                userRepository.deleteById(user.getId());
            }
        }
    }

    @Test
    void reflectsDatabaseRoleChangesImmediatelyAndRejectsMismatchedIdentityClaims() throws Exception {
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        User user = null;

        try {
            user = userService.registerUser(
                    "Role Change User",
                    "role." + suffix + "@example.com",
                    passwordEncoder.encode("StrongPass1"),
                    null,
                    UserRole.CITIZEN
            );
            String token = jwtService.generateToken(user);

            // Initially CITIZEN: allowed citizen-only, denied admin-only.
            mockMvc.perform(get("/api/test-live-auth/citizen-only")
                            .header("Authorization", "Bearer " + token))
                    .andExpect(status().isOk());
            mockMvc.perform(get("/api/test-live-auth/admin-only")
                            .header("Authorization", "Bearer " + token))
                    .andExpect(status().isForbidden());

            // Change role to ADMIN in DB while reusing the SAME previously issued JWT.
            userService.changeRole(user.getId(), UserRole.ADMIN);

            // Next request immediately uses DB role (ADMIN): old CITIZEN permission denied, ADMIN allowed.
            mockMvc.perform(get("/api/test-live-auth/citizen-only")
                            .header("Authorization", "Bearer " + token))
                    .andExpect(status().isForbidden());
            mockMvc.perform(get("/api/test-live-auth/admin-only")
                            .header("Authorization", "Bearer " + token))
                    .andExpect(status().isOk());

            // Forged/mismatched subject email with valid userId UUID must be rejected with 401.
            Instant now = Instant.now();
            JwtClaimsSet mismatchedClaims = JwtClaimsSet.builder()
                    .issuer(jwtProperties.getIssuer())
                    .subject("other." + suffix + "@example.com")
                    .issuedAt(now)
                    .expiresAt(now.plusSeconds(3600))
                    .claim(JwtService.CLAIM_USER_ID, user.getId().toString())
                    .claim(JwtService.CLAIM_ROLE, UserRole.ADMIN.name())
                    .build();
            String mismatchedToken = jwtEncoder.encode(
                    JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), mismatchedClaims)
            ).getTokenValue();

            mockMvc.perform(get("/api/users/me")
                            .header("Authorization", "Bearer " + mismatchedToken))
                    .andExpect(status().isUnauthorized())
                    .andExpect(jsonPath("$.status").value(401));
        } finally {
            if (user != null) {
                userRepository.deleteById(user.getId());
            }
        }
    }
}
