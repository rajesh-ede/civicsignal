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

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class DepartmentMembershipControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserService userService;

    @Autowired
    private DepartmentService departmentService;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private DepartmentRepository departmentRepository;

    @Autowired
    private DepartmentMembershipRepository membershipRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JwtService jwtService;

    @Test
    void enforcesMembershipBusinessRulesHistoryAndDepartmentScopedAuthorization() throws Exception {
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        List<UUID> userIds = new ArrayList<>();
        List<UUID> deptIds = new ArrayList<>();

        try {
            User admin = userService.registerUser(
                    "M Admin", "madmin." + suffix + "@example.com",
                    passwordEncoder.encode("StrongPass1"), null, UserRole.ADMIN
            );
            User citizen = userService.registerUser(
                    "M Citizen", "mcit." + suffix + "@example.com",
                    passwordEncoder.encode("StrongPass1"), null, UserRole.CITIZEN
            );
            User officer = userService.registerUser(
                    "M Officer", "moff." + suffix + "@example.com",
                    passwordEncoder.encode("StrongPass1"), null, UserRole.DEPARTMENT_OFFICER
            );
            User worker = userService.registerUser(
                    "M Worker", "mwrk." + suffix + "@example.com",
                    passwordEncoder.encode("StrongPass1"), null, UserRole.FIELD_WORKER
            );
            userIds.addAll(List.of(admin.getId(), citizen.getId(), officer.getId(), worker.getId()));

            Department roads = departmentService.createDepartment("MRoads " + suffix, "MR_" + suffix, null);
            Department water = departmentService.createDepartment("MWater " + suffix, "MW_" + suffix, null);
            deptIds.addAll(List.of(roads.getId(), water.getId()));

            String adminToken = jwtService.generateToken(admin);
            String officerToken = jwtService.generateToken(officer);
            String workerToken = jwtService.generateToken(worker);

            // CITIZEN and ADMIN cannot be assigned department memberships (400 Bad Request).
            mockMvc.perform(post("/api/departments/{deptId}/memberships", roads.getId())
                            .header("Authorization", "Bearer " + adminToken)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {"userId": "%s", "primary": true}
                                    """.formatted(citizen.getId())))
                    .andExpect(status().isBadRequest());

            mockMvc.perform(post("/api/departments/{deptId}/memberships", roads.getId())
                            .header("Authorization", "Bearer " + adminToken)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {"userId": "%s", "primary": true}
                                    """.formatted(admin.getId())))
                    .andExpect(status().isBadRequest());

            // ADMIN assigns officer to ROADS (primary) and worker to ROADS (primary).
            MvcResult officerRoadsRes = mockMvc.perform(post("/api/departments/{deptId}/memberships", roads.getId())
                            .header("Authorization", "Bearer " + adminToken)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {"userId": "%s", "primary": true}
                                    """.formatted(officer.getId())))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.primary").value(true))
                    .andExpect(jsonPath("$.active").value(true))
                    .andExpect(content().string(not(containsString("passwordHash"))))
                    .andReturn();
            UUID officerRoadsId = UUID.fromString(
                    objectMapper.readTree(officerRoadsRes.getResponse().getContentAsString()).get("id").asText()
            );

            // Duplicate active membership rejected (409 Conflict).
            mockMvc.perform(post("/api/departments/{deptId}/memberships", roads.getId())
                            .header("Authorization", "Bearer " + adminToken)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {"userId": "%s", "primary": false}
                                    """.formatted(officer.getId())))
                    .andExpect(status().isConflict());

            // Second primary assignment rejected (409 Conflict).
            mockMvc.perform(post("/api/departments/{deptId}/memberships", water.getId())
                            .header("Authorization", "Bearer " + adminToken)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {"userId": "%s", "primary": true}
                                    """.formatted(officer.getId())))
                    .andExpect(status().isConflict());

            // Assign worker to ROADS as primary, and to WATER as non-primary, then swap primary atomically.
            MvcResult workerRoadsRes = mockMvc.perform(post("/api/departments/{deptId}/memberships", roads.getId())
                            .header("Authorization", "Bearer " + adminToken)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {"userId": "%s", "primary": true}
                                    """.formatted(worker.getId())))
                    .andExpect(status().isCreated())
                    .andReturn();
            UUID workerRoadsId = UUID.fromString(
                    objectMapper.readTree(workerRoadsRes.getResponse().getContentAsString()).get("id").asText()
            );

            MvcResult workerWaterRes = mockMvc.perform(post("/api/departments/{deptId}/memberships", water.getId())
                            .header("Authorization", "Bearer " + adminToken)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {"userId": "%s", "primary": false}
                                    """.formatted(worker.getId())))
                    .andExpect(status().isCreated())
                    .andReturn();
            UUID workerWaterId = UUID.fromString(
                    objectMapper.readTree(workerWaterRes.getResponse().getContentAsString()).get("id").asText()
            );

            mockMvc.perform(patch("/api/departments/{deptId}/memberships/{mId}/primary", water.getId(), workerWaterId)
                            .header("Authorization", "Bearer " + adminToken))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.primary").value(true));

            // Department officer can read own department (ROADS), CANNOT read another department (WATER).
            mockMvc.perform(get("/api/departments/{deptId}/memberships", roads.getId())
                            .header("Authorization", "Bearer " + officerToken))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.totalElements").value(2));

            mockMvc.perform(get("/api/departments/{deptId}/memberships/{mId}", roads.getId(), officerRoadsId)
                            .header("Authorization", "Bearer " + officerToken))
                    .andExpect(status().isOk());

            // Cross-department lookup using officer's own URL returns 404.
            mockMvc.perform(get("/api/departments/{deptId}/memberships/{mId}", roads.getId(), workerWaterId)
                            .header("Authorization", "Bearer " + officerToken))
                    .andExpect(status().isNotFound());

            // Accessing WATER department directly returns 403 Forbidden.
            mockMvc.perform(get("/api/departments/{deptId}/memberships", water.getId())
                            .header("Authorization", "Bearer " + officerToken))
                    .andExpect(status().isForbidden());

            // FIELD_WORKER cannot access or mutate department memberships.
            mockMvc.perform(get("/api/departments/{deptId}/memberships", roads.getId())
                            .header("Authorization", "Bearer " + workerToken))
                    .andExpect(status().isForbidden());

            mockMvc.perform(patch("/api/departments/{deptId}/memberships/{mId}/end", roads.getId(), workerRoadsId)
                            .header("Authorization", "Bearer " + workerToken))
                    .andExpect(status().isForbidden());

            // ADMIN ends worker's ROADS membership; activeOnly=true hides it, activeOnly=false preserves history.
            mockMvc.perform(patch("/api/departments/{deptId}/memberships/{mId}/end", roads.getId(), workerRoadsId)
                            .header("Authorization", "Bearer " + adminToken))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.active").value(false))
                    .andExpect(jsonPath("$.endedAt").isNotEmpty());

            mockMvc.perform(get("/api/departments/{deptId}/memberships", roads.getId())
                            .param("activeOnly", "true")
                            .header("Authorization", "Bearer " + adminToken))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.totalElements").value(1));

            mockMvc.perform(get("/api/departments/{deptId}/memberships", roads.getId())
                            .param("activeOnly", "false")
                            .header("Authorization", "Bearer " + adminToken))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.totalElements").value(2));

            // Ending officer's membership revokes their live department access immediately.
            mockMvc.perform(patch("/api/departments/{deptId}/memberships/{mId}/end", roads.getId(), officerRoadsId)
                            .header("Authorization", "Bearer " + adminToken))
                    .andExpect(status().isOk());

            mockMvc.perform(get("/api/departments/{deptId}/memberships", roads.getId())
                            .header("Authorization", "Bearer " + officerToken))
                    .andExpect(status().isForbidden());
        } finally {
            for (UUID userId : userIds) {
                List<DepartmentMembership> rows = membershipRepository.findByUserIdOrderByJoinedAtDesc(userId);
                membershipRepository.deleteAllInBatch(rows);
            }
            userIds.forEach(userRepository::deleteById);
            deptIds.forEach(departmentRepository::deleteById);
        }
    }
}
