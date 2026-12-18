package com.intellihire.recruiter;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.intellihire.TestDatabaseCleaner;
import com.intellihire.authentication.dto.RegisterRequest;
import com.intellihire.company.dto.UpsertCompanyRequest;
import com.intellihire.recruiter.dto.UpdateRecruiterProfileRequest;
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

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class RecruiterProfileIntegrationTest {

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
    void recruiterCanManageProfileAndCompany() throws Exception {
        String token = registerAndGetToken("Karthik Subramanian", "karthik@corp.com", "RECRUITER");

        UpdateRecruiterProfileRequest profileReq = new UpdateRecruiterProfileRequest(
                "Lead Technical Recruiter",
                "+91 9876543210"
        );

        mockMvc.perform(put("/api/v1/recruiter/profile")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(profileReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.jobTitle").value("Lead Technical Recruiter"));

        UpsertCompanyRequest companyReq = new UpsertCompanyRequest(
                "Aether Systems Pvt Ltd",
                "Enterprise SaaS",
                "https://aethersystems.example.com",
                "Chennai, IN",
                "Cloud-native recruitment & analytics software."
        );

        mockMvc.perform(put("/api/v1/recruiter/company")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(companyReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.name").value("Aether Systems Pvt Ltd"))
                .andExpect(jsonPath("$.data.verificationStatus").value("PENDING"));

        mockMvc.perform(get("/api/v1/recruiter/company")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.industry").value("Enterprise SaaS"));
    }

    @Test
    void candidateCannotAccessRecruiterCompanyEndpoint() throws Exception {
        String candidateToken = registerAndGetToken("Meera", "meera@example.com", "CANDIDATE");

        mockMvc.perform(get("/api/v1/recruiter/company")
                        .header("Authorization", "Bearer " + candidateToken))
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
