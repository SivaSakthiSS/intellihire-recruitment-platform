package com.intellihire.administration;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.intellihire.TestDatabaseCleaner;
import com.intellihire.authentication.dto.LoginRequest;
import com.intellihire.authentication.dto.RegisterRequest;
import com.intellihire.company.dto.UpsertCompanyRequest;
import com.intellihire.company.entity.VerificationStatus;
import com.intellihire.matching.dto.MatchingWeights;
import com.intellihire.user.entity.Role;
import com.intellihire.user.entity.RoleName;
import com.intellihire.user.entity.User;
import com.intellihire.user.repository.RoleRepository;
import com.intellihire.user.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AdminAndFairnessIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private TestDatabaseCleaner databaseCleaner;
    @Autowired private RoleRepository roleRepository;
    @Autowired private UserRepository userRepository;
    @Autowired private PasswordEncoder passwordEncoder;

    @BeforeEach
    void setUp() {
        databaseCleaner.cleanAll();
        for (RoleName roleName : RoleName.values()) {
            roleRepository.findByName(roleName)
                    .orElseGet(() -> roleRepository.save(new Role(roleName, roleName.name())));
        }
    }

    @Test
    void adminGovernanceFairnessBenchmarkAndRecruiterAnalyticsWork() throws Exception {
        // Seed admin account
        Role adminRole = roleRepository.findByName(RoleName.ROLE_ADMIN).orElseThrow();
        User admin = new User("admin@intellihire.com", passwordEncoder.encode("AdminPass1"), "Platform Admin");
        admin.addRole(adminRole);
        userRepository.save(admin);

        MvcResult adminLogin = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new LoginRequest("admin@intellihire.com", "AdminPass1"))))
                .andExpect(status().isOk())
                .andReturn();
        String adminToken = objectMapper.readTree(adminLogin.getResponse().getContentAsString())
                .path("data").path("accessToken").asText();

        // Register recruiter & create company
        String recruiterToken = register("Recruiter", "rec10@corp.com", "RECRUITER");
        MvcResult compRes = mockMvc.perform(put("/api/v1/recruiter/company")
                        .header("Authorization", "Bearer " + recruiterToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new UpsertCompanyRequest("Vertex AI Corp", "AI", null, "Pune", "AI platform"))))
                .andExpect(status().isOk())
                .andReturn();
        long companyId = objectMapper.readTree(compRes.getResponse().getContentAsString()).path("data").path("id").asLong();

        // Recruiter cannot access admin endpoints
        mockMvc.perform(get("/api/v1/admin/dashboard")
                        .header("Authorization", "Bearer " + recruiterToken))
                .andExpect(status().isForbidden());

        // Admin verifies company
        mockMvc.perform(patch("/api/v1/admin/companies/" + companyId + "/verify")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"VERIFIED\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.verificationStatus").value(VerificationStatus.VERIFIED.name()));

        // Admin updates matching weights
        mockMvc.perform(put("/api/v1/admin/settings/matching-weights")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new MatchingWeights(0.30, 0.35, 0.15, 0.10, 0.10))))
                .andExpect(status().isOk());

        // Admin runs fairness evaluation
        mockMvc.perform(post("/api/v1/admin/fairness-reports/run")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.perturbationPassRate").value(100.0))
                .andExpect(jsonPath("$.data.maxScoreDrift").value(0.0));

        // Admin runs 3-way research benchmark
        mockMvc.perform(post("/api/v1/admin/evaluation/run?k=3")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.results.length()").value(3));

        // Audit logs recorded
        mockMvc.perform(get("/api/v1/admin/audit-logs")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content.length()").value(org.hamcrest.Matchers.greaterThanOrEqualTo(3)));

        // Recruiter analytics and CSV export
        mockMvc.perform(get("/api/v1/recruiter/analytics")
                        .header("Authorization", "Bearer " + recruiterToken))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/v1/recruiter/reports/export")
                        .header("Authorization", "Bearer " + recruiterToken))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith("text/csv"));
    }

    private String register(String name, String email, String role) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new RegisterRequest(name, email, "StrongPass1", role))))
                .andExpect(status().isCreated())
                .andReturn();
        JsonNode json = objectMapper.readTree(result.getResponse().getContentAsString());
        return json.path("data").path("accessToken").asText();
    }
}
