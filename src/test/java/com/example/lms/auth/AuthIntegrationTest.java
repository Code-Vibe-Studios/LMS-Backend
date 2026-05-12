package com.example.lms.auth;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.example.lms.common.enums.RoleType;
import com.example.lms.common.enums.Status;
import com.example.lms.institute.entity.Institute;
import com.example.lms.institute.repository.InstituteRepository;
import com.example.lms.security.jwt.JwtTokenService;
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
class AuthIntegrationTest {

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

    @Autowired
    private JwtTokenService jwtTokenService;

    @Test
    void loginShouldReturnTokenForSeededSuperAdmin() throws Exception {
        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "email", "codevibestudios@gmail.com",
                                "password", "password"
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.accessToken").isNotEmpty())
                .andExpect(jsonPath("$.data.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.data.user.id").isNumber())
                .andExpect(jsonPath("$.data.user.email").value("codevibestudios@gmail.com"))
                .andExpect(jsonPath("$.data.user.firstName").value("Super"))
                .andExpect(jsonPath("$.data.user.lastName").value("Admin"))
                .andExpect(jsonPath("$.data.user.phone").value("9999999999"))
                .andExpect(jsonPath("$.data.user.role").value("SUPER_ADMIN"))
                .andExpect(jsonPath("$.data.user.status").value("ACTIVE"))
                .andExpect(jsonPath("$.data.user.password").doesNotExist());
    }

    @Test
    void loginShouldRejectInstituteAdminWhenInstituteInactive() throws Exception {
        Institute inactiveInstitute = instituteRepository.save(Institute.builder()
                .name("ABC Institute")
                .code("ABC001")
                .email("contact@abc.com")
                .phone("9876543210")
                .address("Hyderabad")
                .status(Status.INACTIVE)
                .build());

        userRepository.save(User.builder()
                .institute(inactiveInstitute)
                .firstName("John")
                .lastName("Doe")
                .email("john@abc.com")
                .phone("9999999999")
                .password(passwordEncoder.encode("Admin@123"))
                .role(RoleType.INSTITUTE_ADMIN)
                .status(Status.ACTIVE)
                .build());

        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "email", "john@abc.com",
                                "password", "Admin@123"
                        ))))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.message").value("User or institute is inactive"));
    }

    @Test
    void meShouldReturnCurrentAuthenticatedUserWithoutNestedWrapper() throws Exception {
        String token = loginAndGetToken("codevibestudios@gmail.com", "password");

        mockMvc.perform(get("/api/v1/auth/me")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.message").value("User fetched successfully"))
                .andExpect(jsonPath("$.data.id").isNumber())
                .andExpect(jsonPath("$.data.email").value("codevibestudios@gmail.com"))
                .andExpect(jsonPath("$.data.role").value("SUPER_ADMIN"))
                .andExpect(jsonPath("$.data.status").value("ACTIVE"))
                .andExpect(jsonPath("$.data.user").doesNotExist());
    }

    @Test
    void meShouldRequireAuthentication() throws Exception {
        mockMvc.perform(get("/api/v1/auth/me"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.message").value("Authentication required"));
    }

    @Test
    void loginTokenShouldContainCanonicalSubjectRoleAndUserIdClaims() throws Exception {
        String token = loginAndGetToken("codevibestudios@gmail.com", "password");

        assertEquals("codevibestudios@gmail.com", jwtTokenService.extractUsername(token));
        assertEquals("SUPER_ADMIN", jwtTokenService.extractRole(token));
        assertNotNull(jwtTokenService.extractUserId(token));
    }

    @Test
    void superAdminDashboardShouldAcceptBearerTokenFromLogin() throws Exception {
        String token = loginAndGetToken("codevibestudios@gmail.com", "password");

        mockMvc.perform(get("/api/v1/super-admin/dashboard")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));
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
