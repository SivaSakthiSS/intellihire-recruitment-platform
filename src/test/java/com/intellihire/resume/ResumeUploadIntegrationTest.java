package com.intellihire.resume;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.intellihire.authentication.dto.RegisterRequest;
import com.intellihire.authentication.repository.RefreshTokenRepository;
import com.intellihire.candidate.entity.EducationLevel;
import com.intellihire.candidate.repository.CandidateProfileRepository;
import com.intellihire.company.repository.CompanyRepository;
import com.intellihire.job.repository.JobRepository;
import com.intellihire.recruiter.repository.RecruiterProfileRepository;
import com.intellihire.resume.dto.ConfirmExtractionRequest;
import com.intellihire.resume.repository.ResumeExtractionRepository;
import com.intellihire.resume.repository.ResumeRepository;
import com.intellihire.resume.service.ResumeFileValidator;
import com.intellihire.skill.entity.Skill;
import com.intellihire.skill.entity.SkillSynonym;
import com.intellihire.skill.repository.SkillRepository;
import com.intellihire.skill.repository.SkillSynonymRepository;
import com.intellihire.user.entity.Role;
import com.intellihire.user.entity.RoleName;
import com.intellihire.user.repository.RoleRepository;
import com.intellihire.user.repository.UserRepository;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.util.List;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ResumeUploadIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private RoleRepository roleRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private CandidateProfileRepository candidateProfileRepository;

    @Autowired
    private SkillRepository skillRepository;

    @Autowired
    private SkillSynonymRepository skillSynonymRepository;

    @Autowired
    private com.intellihire.TestDatabaseCleaner databaseCleaner;

    @BeforeEach
    void setUp() {
        databaseCleaner.cleanAll();

        for (RoleName roleName : RoleName.values()) {
            roleRepository.findByName(roleName)
                    .orElseGet(() -> roleRepository.save(new Role(roleName, roleName.name())));
        }

        Skill javaSkill = skillRepository.save(new Skill("Java Programming", "Programming Language", null));
        skillSynonymRepository.save(new SkillSynonym(javaSkill, "Java"));
        Skill springSkill = skillRepository.save(new Skill("Spring Boot Framework", "Backend Framework", null));
        skillSynonymRepository.save(new SkillSynonym(springSkill, "Spring Boot"));
    }

    @Test
    void uploadParseAndConfirmResumeUpdatesCandidateProfile() throws Exception {
        String token = registerCandidate("Rohan Verma", "rohan@example.com");
        byte[] pdfBytes = createSamplePdf("B.Tech Computer Science. 3 years experience in Java and Spring Boot.");

        MockMultipartFile file = new MockMultipartFile(
                "file",
                "rohan_resume.pdf",
                ResumeFileValidator.PDF_MIME,
                pdfBytes
        );

        MvcResult uploadResult = mockMvc.perform(multipart("/api/v1/candidates/me/resumes")
                        .file(file)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.parseStatus").value("PARSED"))
                .andExpect(jsonPath("$.data.extractedData.detectedEducation").value("BACHELORS"))
                .andExpect(jsonPath("$.data.extractedData.skills.length()").value(2))
                .andReturn();

        long resumeId = objectMapper.readTree(uploadResult.getResponse().getContentAsString())
                .path("data").path("resumeId").asLong();

        ConfirmExtractionRequest confirmReq = new ConfirmExtractionRequest(
                List.of("Java Programming", "Spring Boot Framework"),
                new BigDecimal("3.0"),
                EducationLevel.BACHELORS
        );

        mockMvc.perform(put("/api/v1/candidates/me/resumes/" + resumeId + "/extraction")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(confirmReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.verifiedByCandidate").value(true));

        // Another candidate must not access Rohan's resume extraction
        String otherToken = registerCandidate("Other User", "other@example.com");
        mockMvc.perform(get("/api/v1/candidates/me/resumes/" + resumeId + "/extraction")
                        .header("Authorization", "Bearer " + otherToken))
                .andExpect(status().isNotFound());
    }

    private String registerCandidate(String name, String email) throws Exception {
        RegisterRequest req = new RegisterRequest(name, email, "StrongPass1", "CANDIDATE");
        MvcResult result = mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated())
                .andReturn();
        JsonNode json = objectMapper.readTree(result.getResponse().getContentAsString());
        return json.path("data").path("accessToken").asText();
    }

    private byte[] createSamplePdf(String text) throws Exception {
        try (PDDocument doc = new PDDocument();
             ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            PDPage page = new PDPage();
            doc.addPage(page);
            try (PDPageContentStream cs = new PDPageContentStream(doc, page)) {
                cs.beginText();
                cs.setFont(new PDType1Font(Standard14Fonts.FontName.HELVETICA), 12);
                cs.newLineAtOffset(50, 700);
                cs.showText(text);
                cs.endText();
            }
            doc.save(out);
            return out.toByteArray();
        }
    }
}
