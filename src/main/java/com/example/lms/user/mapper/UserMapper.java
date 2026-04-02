package com.example.lms.user.mapper;

import com.example.lms.common.enums.RoleType;
import com.example.lms.institute.entity.Institute;
import com.example.lms.institute.mapper.InstituteMapper;
import com.example.lms.user.dto.CreateInstituteAdminRequest;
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
        return User.builder()
                .institute(institute)
                .firstName(request.firstName().trim())
                .lastName(request.lastName().trim())
                .email(request.email().trim().toLowerCase(Locale.ROOT))
                .phone(request.phone().trim())
                .password(encodedPassword)
                .role(RoleType.INSTITUTE_ADMIN)
                .status(request.status())
                .build();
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
}

