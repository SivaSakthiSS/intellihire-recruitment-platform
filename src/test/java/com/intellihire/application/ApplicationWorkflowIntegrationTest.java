package com.intellihire.application;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.intellihire.TestDatabaseCleaner;
import com.intellihire.application.dto.ApplyJobRequest;
import com.intellihire.application.dto.UpdateApplicationStatusRequest;
import com.intellihire.application.entity.ApplicationStatus;
import com.intellihire.authentication.dto.RegisterRequest;
import com.intellihire.candidate.dto.CandidateSkillRequest;
import com.intellihire.candidate.entity.EducationLevel;
import com.intellihire.candidate.entity.ProficiencyLevel;
import com.intellihire.company.dto.UpsertCompanyRequest;
import com.intellihire.job.dto.CreateOrUpdateJobRequest;
import com.intellihire.job.dto.JobSkillRequest;
import com.intellihire.job.entity.EmploymentType;
import com.intellihire.job.entity.SkillRequirementType;
import com.intellihire.skill.entity.Skill;
import com.intellihire.skill.repository.SkillRepository;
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
import java.util.List;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ApplicationWorkflowIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private TestDatabaseCleaner databaseCleaner;
    @Autowired private RoleRepository roleRepository;
    @Autowired private SkillRepository skillRepository;

    @BeforeEach
    void setUp() {
        databaseCleaner.cleanAll();
        for (RoleName roleName : RoleName.values()) {
            roleRepository.findByName(roleName)
                    .orElseGet(() -> roleRepository.save(new Role(roleName, roleName.name())));
        }
        skillRepository.save(new Skill("Java Programming", "Programming Language", null));
    }

    @Test
    void applyPreventDuplicatesAndRecruiterShortlistFlow() throws Exception {
        String recruiterToken = register("Recruiter", "rec@app.com", "RECRUITER");
        mockMvc.perform(put("/api/v1/recruiter/company")
                        .header("Authorization", "Bearer " + recruiterToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new UpsertCompanyRequest("FinTech Labs", "FinTech", null, "Mumbai", "Payments"))))
                .andExpect(status().isOk());

        CreateOrUpdateJobRequest jobReq = new CreateOrUpdateJobRequest(
                "Java Developer",
                "Build core payment services in Java Programming and Spring.",
                null, "Engineering", EmploymentType.FULL_TIME, "Mumbai", false,
                new BigDecimal("1.0"), null, EducationLevel.BACHELORS,
                null, null, "INR", null, true,
                List.of(new JobSkillRequest("Java Programming", SkillRequirementType.REQUIRED, null, BigDecimal.ONE))
        );
        MvcResult jobRes = mockMvc.perform(post("/api/v1/recruiter/jobs")
                        .header("Authorization", "Bearer " + recruiterToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(jobReq)))
                .andExpect(status().isCreated())
                .andReturn();
        long jobId = objectMapper.readTree(jobRes.getResponse().getContentAsString()).path("data").path("id").asLong();

        String candToken = register("Siddharth", "sid@app.com", "CANDIDATE");
        mockMvc.perform(post("/api/v1/candidates/me/skills")
                        .header("Authorization", "Bearer " + candToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new CandidateSkillRequest("Java Programming", ProficiencyLevel.EXPERT, null))))
                .andExpect(status().isCreated());

        // Apply
        MvcResult applyRes = mockMvc.perform(post("/api/v1/jobs/" + jobId + "/applications")
                        .header("Authorization", "Bearer " + candToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new ApplyJobRequest(null, "Excited to contribute"))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.status").value("APPLIED"))
                .andExpect(jsonPath("$.data.matchResult.overallScore").isNumber())
                .andReturn();
        long appId = objectMapper.readTree(applyRes.getResponse().getContentAsString()).path("data").path("id").asLong();

        // Duplicate application must return 409 Conflict
        mockMvc.perform(post("/api/v1/jobs/" + jobId + "/applications")
                        .header("Authorization", "Bearer " + candToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new ApplyJobRequest(null, "Retry"))))
                .andExpect(status().isConflict());

        // Cross-user access denied
        String otherCandToken = register("Other", "other@app.com", "CANDIDATE");
        mockMvc.perform(get("/api/v1/applications/" + appId)
                        .header("Authorization", "Bearer " + otherCandToken))
                .andExpect(status().isForbidden());

        // Recruiter views applicants and shortlists
        mockMvc.perform(get("/api/v1/recruiter/jobs/" + jobId + "/applicants")
                        .header("Authorization", "Bearer " + recruiterToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(1))
                .andExpect(jsonPath("$.data[0].candidateName").value("Siddharth"));

        mockMvc.perform(patch("/api/v1/recruiter/applications/" + appId + "/status")
                        .header("Authorization", "Bearer " + recruiterToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new UpdateApplicationStatusRequest(ApplicationStatus.SHORTLISTED))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("SHORTLISTED"));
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
