package com.example.lms.user.mapper;

import com.example.lms.common.enums.RoleType;
import com.example.lms.institute.entity.Institute;
import com.example.lms.institute.mapper.InstituteMapper;
import com.example.lms.user.dto.CreateInstituteAdminRequest;
import com.example.lms.user.dto.CreateManagerRequest;
import com.example.lms.user.dto.CreateStudentRequest;
import com.example.lms.user.dto.CreateTeacherRequest;
import com.example.lms.user.dto.UserResponse;
import com.example.lms.user.entity.User;
import java.util.Locale;
import org.springframework.stereotype.Component;

@Component
public class UserMapper {

    private final InstituteMapper instituteMapper;

    public UserMapper(InstituteMapper instituteMapper) {
        this.instituteMapper = instituteMapper;
    }

    public User toInstituteAdmin(CreateInstituteAdminRequest request, Institute institute, String encodedPassword) {
        return buildInstituteUser(
                request.firstName(),
                request.lastName(),
                request.email(),
                request.phone(),
                encodedPassword,
                request.status(),
                institute,
                RoleType.INSTITUTE_ADMIN
        );
    }

    public User toTeacher(CreateTeacherRequest request, Institute institute, String encodedPassword) {
        return buildInstituteUser(
                request.firstName(),
                request.lastName(),
                request.email(),
                request.phone(),
                encodedPassword,
                request.status(),
                institute,
                RoleType.TEACHER
        );
    }

    public User toManager(CreateManagerRequest request, Institute institute, String encodedPassword) {
        return buildInstituteUser(
                request.firstName(),
                request.lastName(),
                request.email(),
                request.phone(),
                encodedPassword,
                request.status(),
                institute,
                RoleType.MANAGER
        );
    }

    public User toStudent(CreateStudentRequest request, Institute institute, String encodedPassword) {
        return buildInstituteUser(
                request.firstName(),
                request.lastName(),
                request.email(),
                request.phone(),
                encodedPassword,
                request.status(),
                institute,
                RoleType.STUDENT
        );
    }

    public UserResponse toResponse(User user) {
        return new UserResponse(
                user.getId(),
                user.getFirstName(),
                user.getLastName(),
                user.getEmail(),
                user.getPhone(),
                user.getRole(),
                user.getStatus(),
                instituteMapper.toSummaryResponse(user.getInstitute())
        );
    }

    private User buildInstituteUser(
            String firstName,
            String lastName,
            String email,
            String phone,
            String encodedPassword,
            com.example.lms.common.enums.Status status,
            Institute institute,
            RoleType role) {
        return User.builder()
                .institute(institute)
                .firstName(firstName.trim())
                .lastName(lastName.trim())
                .email(email.trim().toLowerCase(Locale.ROOT))
                .phone(phone.trim())
                .password(encodedPassword)
                .role(role)
                .status(status)
                .build();
    }
}
