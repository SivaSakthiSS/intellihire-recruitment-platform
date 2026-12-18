package com.intellihire.job;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.intellihire.authentication.dto.RegisterRequest;
import com.intellihire.authentication.repository.RefreshTokenRepository;
import com.intellihire.candidate.entity.EducationLevel;
import com.intellihire.candidate.repository.CandidateProfileRepository;
import com.intellihire.company.dto.UpsertCompanyRequest;
import com.intellihire.company.repository.CompanyRepository;
import com.intellihire.job.dto.CreateOrUpdateJobRequest;
import com.intellihire.job.dto.ExtractJobRequirementsRequest;
import com.intellihire.job.dto.JobSkillRequest;
import com.intellihire.job.dto.UpdateJobStatusRequest;
import com.intellihire.job.entity.EmploymentType;
import com.intellihire.job.entity.JobStatus;
import com.intellihire.job.entity.SkillRequirementType;
import com.intellihire.job.repository.JobRepository;
import com.intellihire.recruiter.repository.RecruiterProfileRepository;
import com.intellihire.resume.repository.ResumeExtractionRepository;
import com.intellihire.resume.repository.ResumeRepository;
import com.intellihire.skill.entity.Skill;
import com.intellihire.skill.entity.SkillSynonym;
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
class JobManagementIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired private RoleRepository roleRepository;
    @Autowired private SkillRepository skillRepository;
    @Autowired private SkillSynonymRepository skillSynonymRepository;
    @Autowired private com.intellihire.TestDatabaseCleaner databaseCleaner;

    @BeforeEach
    void setUp() {
        databaseCleaner.cleanAll();

        for (RoleName roleName : RoleName.values()) {
            roleRepository.findByName(roleName)
                    .orElseGet(() -> roleRepository.save(new Role(roleName, roleName.name())));
        }

        Skill java = skillRepository.save(new Skill("Java Programming", "Programming Language", null));
        skillSynonymRepository.save(new SkillSynonym(java, "Java"));
        Skill spring = skillRepository.save(new Skill("Spring Boot Framework", "Backend Framework", null));
        skillSynonymRepository.save(new SkillSynonym(spring, "Spring Boot"));
    }

    @Test
    void recruiterCanExtractCreatePublishAndPublicCanSearchJobs() throws Exception {
        String recruiterToken = registerRecruiter("Arjun Mehta", "arjun@techcorp.com");
        setupCompany(recruiterToken, "TechCorp India");

        ExtractJobRequirementsRequest extractReq = new ExtractJobRequirementsRequest(
                "Senior Java Backend Engineer",
                "Looking for B.Tech graduates with 3+ years of experience in Java and Spring Boot."
        );

        mockMvc.perform(post("/api/v1/recruiter/jobs/extract-requirements")
                        .header("Authorization", "Bearer " + recruiterToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(extractReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.detectedEducation").value("BACHELORS"))
                .andExpect(jsonPath("$.data.skills.length()").value(2));

        CreateOrUpdateJobRequest createReq = new CreateOrUpdateJobRequest(
                "Senior Java Backend Engineer",
                "Build explainable AI recruitment services using Java 21, Spring Boot, and MySQL.",
                "Design REST APIs and matching pipelines",
                "Engineering",
                EmploymentType.FULL_TIME,
                "Bengaluru, IN",
                true,
                new BigDecimal("2.0"),
                new BigDecimal("5.0"),
                EducationLevel.BACHELORS,
                new BigDecimal("1200000"),
                new BigDecimal("2200000"),
                "INR",
                null,
                true,
                List.of(
                        new JobSkillRequest("Java Programming", SkillRequirementType.REQUIRED, new BigDecimal("2.0"), BigDecimal.ONE),
                        new JobSkillRequest("Spring Boot Framework", SkillRequirementType.REQUIRED, new BigDecimal("1.5"), BigDecimal.ONE)
                )
        );

        MvcResult createResult = mockMvc.perform(post("/api/v1/recruiter/jobs")
                        .header("Authorization", "Bearer " + recruiterToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(createReq)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.status").value("PUBLISHED"))
                .andExpect(jsonPath("$.data.skills.length()").value(2))
                .andReturn();

        long jobId = objectMapper.readTree(createResult.getResponse().getContentAsString())
                .path("data").path("id").asLong();

        // Public search finds published job
        mockMvc.perform(get("/api/v1/jobs")
                        .param("q", "Java")
                        .param("remoteAllowed", "true"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content.length()").value(1))
                .andExpect(jsonPath("$.data.content[0].title").value("Senior Java Backend Engineer"));

        // Another recruiter cannot pause Arjun's job
        String otherRecruiterToken = registerRecruiter("Other Recruiter", "other@corp.com");
        mockMvc.perform(patch("/api/v1/recruiter/jobs/" + jobId + "/status")
                        .header("Authorization", "Bearer " + otherRecruiterToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new UpdateJobStatusRequest(JobStatus.PAUSED))))
                .andExpect(status().isNotFound());

        // Owner pauses job -> no longer returned in public search
        mockMvc.perform(patch("/api/v1/recruiter/jobs/" + jobId + "/status")
                        .header("Authorization", "Bearer " + recruiterToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new UpdateJobStatusRequest(JobStatus.PAUSED))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("PAUSED"));

        mockMvc.perform(get("/api/v1/jobs").param("q", "Java"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content.length()").value(0));
    }

    private String registerRecruiter(String name, String email) throws Exception {
        RegisterRequest req = new RegisterRequest(name, email, "StrongPass1", "RECRUITER");
        MvcResult result = mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated())
                .andReturn();
        JsonNode json = objectMapper.readTree(result.getResponse().getContentAsString());
        return json.path("data").path("accessToken").asText();
    }

    private void setupCompany(String token, String name) throws Exception {
        UpsertCompanyRequest req = new UpsertCompanyRequest(name, "Software", null, "Bengaluru", "Tech company");
        mockMvc.perform(put("/api/v1/recruiter/company")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk());
    }
}
