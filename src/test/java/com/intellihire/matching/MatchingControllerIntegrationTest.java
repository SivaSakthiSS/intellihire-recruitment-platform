package com.intellihire.matching;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.intellihire.authentication.dto.RegisterRequest;
import com.intellihire.authentication.repository.RefreshTokenRepository;
import com.intellihire.candidate.dto.CandidateSkillRequest;
import com.intellihire.candidate.dto.UpdateCandidateProfileRequest;
import com.intellihire.candidate.entity.EducationLevel;
import com.intellihire.candidate.entity.ProficiencyLevel;
import com.intellihire.candidate.repository.CandidateProfileRepository;
import com.intellihire.company.dto.UpsertCompanyRequest;
import com.intellihire.company.repository.CompanyRepository;
import com.intellihire.explanation.repository.MatchResultRepository;
import com.intellihire.job.dto.CreateOrUpdateJobRequest;
import com.intellihire.job.dto.JobSkillRequest;
import com.intellihire.job.entity.EmploymentType;
import com.intellihire.job.entity.SkillRequirementType;
import com.intellihire.job.repository.JobRepository;
import com.intellihire.matching.dto.CounterfactualRequest;
import com.intellihire.recruiter.repository.RecruiterProfileRepository;
import com.intellihire.resume.repository.ResumeExtractionRepository;
import com.intellihire.resume.repository.ResumeRepository;
import com.intellihire.skill.entity.Skill;
import com.intellihire.skill.repository.SkillRepository;
import com.intellihire.skill.repository.SkillSynonymRepository;
import com.intellihire.user.entity.Role;
import com.intellihire.user.entity.RoleName;
import com.intellihire.user.repository.RoleRepository;
import com.intellihire.user.repository.UserRepository;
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
import java.util.List;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class MatchingControllerIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private RoleRepository roleRepository;
    @Autowired private SkillRepository skillRepository;
    @Autowired private com.intellihire.TestDatabaseCleaner databaseCleaner;

    @BeforeEach
    void setUp() {
        databaseCleaner.cleanAll();

        for (RoleName roleName : RoleName.values()) {
            roleRepository.findByName(roleName)
                    .orElseGet(() -> roleRepository.save(new Role(roleName, roleName.name())));
        }

        skillRepository.save(new Skill("Java Programming", "Programming Language", null));
        skillRepository.save(new Skill("Spring Boot Framework", "Backend Framework", null));
        skillRepository.save(new Skill("Photoshop", "Design", null));
    }

    @Test
    void candidatePreviewsMatchAndRunsCounterfactualSimulation() throws Exception {
        String recruiterToken = register("Recruiter", "rec@corp.com", "RECRUITER");
        mockMvc.perform(put("/api/v1/recruiter/company")
                        .header("Authorization", "Bearer " + recruiterToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new UpsertCompanyRequest("TechCo", "IT", null, "Chennai", "Software"))))
                .andExpect(status().isOk());

        CreateOrUpdateJobRequest jobReq = new CreateOrUpdateJobRequest(
                "Java Backend Developer",
                "Develop REST services with Java Programming and Spring Boot Framework.",
                null, "Engineering", EmploymentType.FULL_TIME, "Chennai", true,
                new BigDecimal("1.0"), new BigDecimal("4.0"), EducationLevel.BACHELORS,
                null, null, "INR", null, true,
                List.of(
                        new JobSkillRequest("Java Programming", SkillRequirementType.REQUIRED, null, BigDecimal.ONE),
                        new JobSkillRequest("Spring Boot Framework", SkillRequirementType.REQUIRED, null, BigDecimal.ONE)
                )
        );
        MvcResult jobRes = mockMvc.perform(post("/api/v1/recruiter/jobs")
                        .header("Authorization", "Bearer " + recruiterToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(jobReq)))
                .andExpect(status().isCreated())
                .andReturn();
        long jobId = objectMapper.readTree(jobRes.getResponse().getContentAsString()).path("data").path("id").asLong();

        String candToken = register("Dev", "dev@example.com", "CANDIDATE");
        mockMvc.perform(put("/api/v1/candidates/me")
                        .header("Authorization", "Bearer " + candToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new UpdateCandidateProfileRequest(
                                "Java Dev", "Java Programming experience", new BigDecimal("2.0"),
                                EducationLevel.BACHELORS, "Chennai", null, null))))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/v1/candidates/me/skills")
                        .header("Authorization", "Bearer " + candToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new CandidateSkillRequest("Java Programming", ProficiencyLevel.ADVANCED, null))))
                .andExpect(status().isCreated());

        // Preview match: 1 required skill matched, 1 missing
        mockMvc.perform(get("/api/v1/matching/jobs/" + jobId + "/preview")
                        .header("Authorization", "Bearer " + candToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.matchedRequiredSkills[0]").value("Java Programming"))
                .andExpect(jsonPath("$.data.missingRequiredSkills[0]").value("Spring Boot Framework"));

        // Counterfactual with missing required skill increases score
        mockMvc.perform(post("/api/v1/matching/counterfactual")
                        .header("Authorization", "Bearer " + candToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new CounterfactualRequest(jobId, List.of("Spring Boot Framework")))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.overallDelta").value(org.hamcrest.Matchers.greaterThan(0.0)))
                .andExpect(jsonPath("$.data.remainingMissingRequiredSkills").isEmpty());

        // Counterfactual with unrelated skill yields <= 0.0 delta (never inflates score)
        mockMvc.perform(post("/api/v1/matching/counterfactual")
                        .header("Authorization", "Bearer " + candToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new CounterfactualRequest(jobId, List.of("Photoshop")))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.overallDelta").value(org.hamcrest.Matchers.lessThanOrEqualTo(0.0)));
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
