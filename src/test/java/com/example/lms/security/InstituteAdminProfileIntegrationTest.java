package com.example.lms.security;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.example.lms.common.enums.RoleType;
import com.example.lms.common.enums.Status;
import com.example.lms.institute.entity.Institute;
import com.example.lms.institute.repository.InstituteRepository;
import com.example.lms.user.entity.User;
import com.example.lms.user.repository.UserRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class InstituteAdminProfileIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private InstituteRepository instituteRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Test
    void instituteAdminShouldGetAndUpdateOwnProfile() throws Exception {
        seedInstituteAdmin();
        String token = loginAndGetToken("john@abc.com", "Admin@123");

        mockMvc.perform(get("/api/v1/institute-admin/profile")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.email").value("john@abc.com"))
                .andExpect(jsonPath("$.data.role").value("INSTITUTE_ADMIN"))
                .andExpect(jsonPath("$.data.institute.code").value("ABC001"));

        mockMvc.perform(put("/api/v1/institute-admin/profile")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "firstName", "Johnny",
                                "lastName", "Doe",
                                "phone", "8888888888"
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.firstName").value("Johnny"))
                .andExpect(jsonPath("$.data.phone").value("8888888888"));
    }

    private void seedInstituteAdmin() {
        Institute institute = instituteRepository.save(Institute.builder()
                .name("ABC Institute")
                .code("ABC001")
                .email("contact@abc.com")
                .phone("9876543210")
                .address("Hyderabad")
                .status(Status.ACTIVE)
                .build());

        userRepository.save(User.builder()
                .institute(institute)
                .firstName("John")
                .lastName("Doe")
                .email("john@abc.com")
                .phone("9999999999")
                .password(passwordEncoder.encode("Admin@123"))
                .role(RoleType.INSTITUTE_ADMIN)
                .status(Status.ACTIVE)
                .build());
    }

    private String loginAndGetToken(String email, String password) throws Exception {
        String response = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "email", email,
                                "password", password
                        ))))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();

        JsonNode root = objectMapper.readTree(response);
        return root.path("data").path("accessToken").asText();
    }
}

