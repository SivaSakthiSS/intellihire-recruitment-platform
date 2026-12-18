package com.intellihire.candidate;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.intellihire.TestDatabaseCleaner;
import com.intellihire.authentication.dto.RegisterRequest;
import com.intellihire.candidate.dto.CandidateCertificationRequest;
import com.intellihire.candidate.dto.CandidateProjectRequest;
import com.intellihire.candidate.dto.CandidateSkillRequest;
import com.intellihire.candidate.dto.UpdateCandidateProfileRequest;
import com.intellihire.candidate.entity.EducationLevel;
import com.intellihire.candidate.entity.ProficiencyLevel;
import com.intellihire.user.entity.Role;
import com.intellihire.user.entity.RoleName;
import com.intellihire.user.repository.RoleRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class CandidateProfileIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private RoleRepository roleRepository;

    @Autowired
    private TestDatabaseCleaner databaseCleaner;

    @BeforeEach
    void setUp() {
        databaseCleaner.cleanAll();
        for (RoleName roleName : RoleName.values()) {
            roleRepository.findByName(roleName)
                    .orElseGet(() -> roleRepository.save(new Role(roleName, roleName.name())));
        }
    }

    @Test
    void candidateCanManageProfileSkillsProjectsAndCertifications() throws Exception {
        String token = registerAndGetToken("Ananya Rao", "ananya@example.com", "CANDIDATE");

        UpdateCandidateProfileRequest profileReq = new UpdateCandidateProfileRequest(
                "Java Backend Engineer",
                "Experienced in Spring Boot and MySQL.",
                new BigDecimal("2.5"),
                EducationLevel.BACHELORS,
                "Bengaluru, IN",
                "https://linkedin.com/in/ananya",
                "https://github.com/ananya"
        );

        mockMvc.perform(put("/api/v1/candidates/me")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(profileReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.headline").value("Java Backend Engineer"))
                .andExpect(jsonPath("$.data.completenessScore").value(70));

        CandidateSkillRequest skillReq = new CandidateSkillRequest(
                "Java",
                ProficiencyLevel.ADVANCED,
                new BigDecimal("2.5")
        );

        mockMvc.perform(post("/api/v1/candidates/me/skills")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(skillReq)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.skills[0].skillName").value("Java"))
                .andExpect(jsonPath("$.data.completenessScore").value(90));

        CandidateProjectRequest projReq = new CandidateProjectRequest(
                "IntelliHire",
                "Explainable recruitment engine",
                "Java, Spring Boot, MySQL",
                "https://github.com/ananya/intellihire",
                LocalDate.of(2026, 1, 1),
                LocalDate.of(2026, 4, 1)
        );

        mockMvc.perform(post("/api/v1/candidates/me/projects")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(projReq)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.projects[0].title").value("IntelliHire"))
                .andExpect(jsonPath("$.data.completenessScore").value(100));

        CandidateCertificationRequest certReq = new CandidateCertificationRequest(
                "Oracle Certified Java Programmer",
                "Oracle",
                LocalDate.of(2025, 6, 1),
                null,
                "OCJP-123"
        );

        mockMvc.perform(post("/api/v1/candidates/me/certifications")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(certReq)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.certifications[0].issuingOrg").value("Oracle"));
    }

    @Test
    void recruiterCannotAccessCandidateProfileEndpoint() throws Exception {
        String recruiterToken = registerAndGetToken("Vikram Nair", "vikram@example.com", "RECRUITER");

        mockMvc.perform(get("/api/v1/candidates/me")
                        .header("Authorization", "Bearer " + recruiterToken))
                .andExpect(status().isForbidden());
    }

    private String registerAndGetToken(String name, String email, String role) throws Exception {
        RegisterRequest req = new RegisterRequest(name, email, "StrongPass1", role);
        MvcResult result = mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated())
                .andReturn();
        JsonNode json = objectMapper.readTree(result.getResponse().getContentAsString());
        return json.path("data").path("accessToken").asText();
    }
}
