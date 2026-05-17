package com.example.lms.profile;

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
class AuthenticatedProfileIntegrationTest {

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
    void sharedProfileApiShouldFetchForAllRoles() throws Exception {
        Institute institute = seedInstitute();
        seedUser(institute, "Ivy", "Admin", "ivy.admin@abc.com", "Admin@123", RoleType.INSTITUTE_ADMIN, "9999999990");
        seedUser(institute, "Maya", "Manager", "maya.manager@abc.com", "Manager@123", RoleType.MANAGER, "9999999993");
        seedUser(institute, "Tom", "Teacher", "tom.teacher@abc.com", "Teacher@123", RoleType.TEACHER, "9999999991");
        seedUser(institute, "Sara", "Student", "sara.student@abc.com", "Student@123", RoleType.STUDENT, "9999999992");

        String superAdminToken = loginAndGetToken("codevibestudios@gmail.com", "password");
        String adminToken = loginAndGetToken("ivy.admin@abc.com", "Admin@123");
        String managerToken = loginAndGetToken("maya.manager@abc.com", "Manager@123");
        String teacherToken = loginAndGetToken("tom.teacher@abc.com", "Teacher@123");
        String studentToken = loginAndGetToken("sara.student@abc.com", "Student@123");

        mockMvc.perform(get("/api/v1/profile/me")
                        .header("Authorization", "Bearer " + superAdminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Profile fetched successfully"))
                .andExpect(jsonPath("$.data.role").value("SUPER_ADMIN"))
                .andExpect(jsonPath("$.data.password").doesNotExist());

        mockMvc.perform(get("/api/v1/profile/me")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.role").value("INSTITUTE_ADMIN"))
                .andExpect(jsonPath("$.data.instituteId").value(institute.getId()))
                .andExpect(jsonPath("$.data.instituteName").value(institute.getName()))
                .andExpect(jsonPath("$.data.password").doesNotExist());

        mockMvc.perform(get("/api/v1/profile/me")
                        .header("Authorization", "Bearer " + managerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.role").value("MANAGER"))
                .andExpect(jsonPath("$.data.instituteId").value(institute.getId()))
                .andExpect(jsonPath("$.data.password").doesNotExist());

        mockMvc.perform(get("/api/v1/profile/me")
                        .header("Authorization", "Bearer " + teacherToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.role").value("TEACHER"))
                .andExpect(jsonPath("$.data.instituteId").value(institute.getId()));

        mockMvc.perform(get("/api/v1/profile/me")
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.role").value("STUDENT"))
                .andExpect(jsonPath("$.data.instituteId").value(institute.getId()));
    }

    @Test
    void updateProfileShouldAllowOnlyNameFields() throws Exception {
        Institute institute = seedInstitute();
        User user = seedUser(institute, "John", "Doe", "john.doe@abc.com", "Admin@123", RoleType.INSTITUTE_ADMIN, "9999999999");
        String token = loginAndGetToken("john.doe@abc.com", "Admin@123");

        mockMvc.perform(put("/api/v1/profile/me")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "firstName", "Johnny",
                                "lastName", "Updated",
                                "email", "hacker@abc.com",
                                "phone", "7777777777",
                                "role", "SUPER_ADMIN",
                                "status", "INACTIVE",
                                "instituteId", 999
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Profile updated successfully"))
                .andExpect(jsonPath("$.data.firstName").value("Johnny"))
                .andExpect(jsonPath("$.data.lastName").value("Updated"))
                .andExpect(jsonPath("$.data.email").value("john.doe@abc.com"))
                .andExpect(jsonPath("$.data.phone").value("9999999999"));

        User saved = userRepository.findById(user.getId()).orElseThrow();
        org.assertj.core.api.Assertions.assertThat(saved.getFirstName()).isEqualTo("Johnny");
        org.assertj.core.api.Assertions.assertThat(saved.getLastName()).isEqualTo("Updated");
        org.assertj.core.api.Assertions.assertThat(saved.getEmail()).isEqualTo("john.doe@abc.com");
        org.assertj.core.api.Assertions.assertThat(saved.getPhone()).isEqualTo("9999999999");
        org.assertj.core.api.Assertions.assertThat(saved.getRole()).isEqualTo(RoleType.INSTITUTE_ADMIN);
        org.assertj.core.api.Assertions.assertThat(saved.getStatus()).isEqualTo(Status.ACTIVE);
        org.assertj.core.api.Assertions.assertThat(saved.getInstitute().getId()).isEqualTo(institute.getId());
    }

    @Test
    void changePasswordShouldSucceedWithValidCurrentPassword() throws Exception {
        Institute institute = seedInstitute();
        seedUser(institute, "Priya", "Teacher", "priya.teacher@abc.com", "Teacher@123", RoleType.TEACHER, "9999999988");
        String token = loginAndGetToken("priya.teacher@abc.com", "Teacher@123");

        mockMvc.perform(put("/api/v1/profile/change-password")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "currentPassword", "Teacher@123",
                                "newPassword", "Teacher@456",
                                "confirmPassword", "Teacher@456"
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Password changed successfully"));

        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "email", "priya.teacher@abc.com",
                                "password", "Teacher@123"
                        ))))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "email", "priya.teacher@abc.com",
                                "password", "Teacher@456"
                        ))))
                .andExpect(status().isOk());
    }

    @Test
    void changePasswordShouldFailWhenCurrentPasswordIsWrong() throws Exception {
        Institute institute = seedInstitute();
        seedUser(institute, "Nina", "Student", "nina.student@abc.com", "Student@123", RoleType.STUDENT, "9999999977");
        String token = loginAndGetToken("nina.student@abc.com", "Student@123");

        mockMvc.perform(put("/api/v1/profile/change-password")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "currentPassword", "Wrong@123",
                                "newPassword", "Student@456",
                                "confirmPassword", "Student@456"
                        ))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Current password is incorrect"));
    }

    @Test
    void changePasswordShouldFailWhenConfirmationDoesNotMatch() throws Exception {
        Institute institute = seedInstitute();
        seedUser(institute, "Ravi", "Admin", "ravi.admin@abc.com", "Admin@123", RoleType.INSTITUTE_ADMIN, "9999999966");
        String token = loginAndGetToken("ravi.admin@abc.com", "Admin@123");

        mockMvc.perform(put("/api/v1/profile/change-password")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "currentPassword", "Admin@123",
                                "newPassword", "Admin@456",
                                "confirmPassword", "Admin@999"
                        ))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("New password and confirm password do not match"));
    }

    @Test
    void changePasswordShouldFailWhenNewPasswordMatchesCurrentPassword() throws Exception {
        Institute institute = seedInstitute();
        seedUser(institute, "Meera", "Student", "meera.student@abc.com", "Student@123", RoleType.STUDENT, "9999999955");
        String token = loginAndGetToken("meera.student@abc.com", "Student@123");

        mockMvc.perform(put("/api/v1/profile/change-password")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "currentPassword", "Student@123",
                                "newPassword", "Student@123",
                                "confirmPassword", "Student@123"
                        ))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("New password cannot be same as current password"));
    }

    private Institute seedInstitute() {
        return instituteRepository.save(Institute.builder()
                .name("ABC Institute")
                .code("ABC001")
                .email("contact@abc.com")
                .phone("9876543210")
                .address("Hyderabad")
                .status(Status.ACTIVE)
                .build());
    }

    private User seedUser(
            Institute institute,
            String firstName,
            String lastName,
            String email,
            String password,
            RoleType role,
            String phone) {
        return userRepository.save(User.builder()
                .institute(institute)
                .firstName(firstName)
                .lastName(lastName)
                .email(email)
                .phone(phone)
                .password(passwordEncoder.encode(password))
                .role(role)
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
