package com.intellihire.interview;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.intellihire.TestDatabaseCleaner;
import com.intellihire.application.dto.ApplyJobRequest;
import com.intellihire.application.dto.CreateFeedbackRequest;
import com.intellihire.application.entity.FeedbackRecommendation;
import com.intellihire.authentication.dto.RegisterRequest;
import com.intellihire.candidate.dto.CandidateSkillRequest;
import com.intellihire.candidate.entity.EducationLevel;
import com.intellihire.candidate.entity.ProficiencyLevel;
import com.intellihire.company.dto.UpsertCompanyRequest;
import com.intellihire.interview.dto.ScheduleInterviewRequest;
import com.intellihire.interview.entity.InterviewMode;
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
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AdvancedRecruitmentIntegrationTest {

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
        skillRepository.save(new Skill("Spring Boot Framework", "Backend Framework", null));
    }

    @Test
    void compareScheduleInterviewNotifyAndRecordFeedback() throws Exception {
        String recruiterToken = register("Recruiter", "rec9@corp.com", "RECRUITER");
        mockMvc.perform(put("/api/v1/recruiter/company")
                        .header("Authorization", "Bearer " + recruiterToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new UpsertCompanyRequest("CloudNine", "SaaS", null, "Hyderabad", "Cloud"))))
                .andExpect(status().isOk());

        CreateOrUpdateJobRequest jobReq = new CreateOrUpdateJobRequest(
                "Backend Engineer",
                "Java Programming and Spring Boot Framework backend role.",
                null, "Engineering", EmploymentType.FULL_TIME, "Hyderabad", true,
                new BigDecimal("1.0"), null, EducationLevel.BACHELORS,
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

        // Candidate 1 (2 skills)
        String cand1Token = register("Candidate One", "c1@app.com", "CANDIDATE");
        addSkill(cand1Token, "Java Programming");
        addSkill(cand1Token, "Spring Boot Framework");
        long app1Id = apply(cand1Token, jobId);

        // Candidate 2 (1 skill)
        String cand2Token = register("Candidate Two", "c2@app.com", "CANDIDATE");
        addSkill(cand2Token, "Java Programming");
        long app2Id = apply(cand2Token, jobId);

        // Compare 2 candidates
        mockMvc.perform(get("/api/v1/recruiter/jobs/" + jobId + "/compare")
                        .param("applicationIds", app1Id + "," + app2Id)
                        .header("Authorization", "Bearer " + recruiterToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.candidates.length()").value(2));

        // Schedule interview for Candidate 1
        ScheduleInterviewRequest intReq = new ScheduleInterviewRequest(
                app1Id,
                Instant.now().plus(2, ChronoUnit.DAYS),
                45,
                InterviewMode.VIDEO,
                "https://meet.example.com/123",
                "Ananya, Karthik",
                "Technical round"
        );
        mockMvc.perform(post("/api/v1/recruiter/interviews")
                        .header("Authorization", "Bearer " + recruiterToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(intReq)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.status").value("SCHEDULED"));

        // Candidate 1 sees interview and notification
        mockMvc.perform(get("/api/v1/interviews")
                        .header("Authorization", "Bearer " + cand1Token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(1));

        mockMvc.perform(get("/api/v1/notifications")
                        .header("Authorization", "Bearer " + cand1Token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content.length()").value(1))
                .andExpect(jsonPath("$.data.content[0].type").value("INTERVIEW_SCHEDULED"));

        // Recruiter records internal feedback; candidate cannot access it
        CreateFeedbackRequest fbReq = new CreateFeedbackRequest(
                5, FeedbackRecommendation.STRONG_HIRE, null, "Strong system design skills");
        mockMvc.perform(post("/api/v1/recruiter/applications/" + app1Id + "/feedback")
                        .header("Authorization", "Bearer " + recruiterToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(fbReq)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.recommendation").value("STRONG_HIRE"));

        mockMvc.perform(get("/api/v1/recruiter/applications/" + app1Id + "/feedback")
                        .header("Authorization", "Bearer " + cand1Token))
                .andExpect(status().isForbidden());
    }

    private void addSkill(String token, String skillName) throws Exception {
        mockMvc.perform(post("/api/v1/candidates/me/skills")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new CandidateSkillRequest(skillName, ProficiencyLevel.ADVANCED, null))))
                .andExpect(status().isCreated());
    }

    private long apply(String token, long jobId) throws Exception {
        MvcResult res = mockMvc.perform(post("/api/v1/jobs/" + jobId + "/applications")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new ApplyJobRequest(null, "Applying"))))
                .andExpect(status().isCreated())
                .andReturn();
        return objectMapper.readTree(res.getResponse().getContentAsString()).path("data").path("id").asLong();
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
