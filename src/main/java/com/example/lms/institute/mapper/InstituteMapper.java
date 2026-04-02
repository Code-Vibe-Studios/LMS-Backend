package com.example.lms.institute.mapper;

import com.example.lms.institute.dto.CreateInstituteRequest;
import com.example.lms.institute.dto.InstituteListItemResponse;
import com.example.lms.institute.dto.InstituteResponse;
import com.example.lms.institute.dto.InstituteSummaryResponse;
import com.example.lms.institute.dto.PaginatedInstituteResponse;
import com.example.lms.institute.entity.Institute;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Component;

@Component
public class InstituteMapper {

    public Institute toEntity(CreateInstituteRequest request, String normalizedCode, String normalizedEmail) {
        return Institute.builder()
                .name(request.name().trim())
                .code(normalizedCode)
                .email(normalizedEmail)
                .phone(request.phone().trim())
                .address(request.address().trim())
                .status(request.status())
                .build();
    }

    public InstituteResponse toResponse(Institute institute) {
        return new InstituteResponse(
                institute.getId(),
                institute.getName(),
                institute.getCode(),
                institute.getEmail(),
                institute.getPhone(),
                institute.getAddress(),
                institute.getStatus(),
                institute.getCreatedAt(),
                institute.getUpdatedAt()
        );
    }

    public InstituteSummaryResponse toSummaryResponse(Institute institute) {
        if (institute == null) {
            return null;
        }

        return new InstituteSummaryResponse(
                institute.getId(),
                institute.getName(),
                institute.getCode(),
                institute.getEmail(),
                institute.getPhone(),
                institute.getAddress(),
                institute.getStatus()
        );
    }

    public InstituteListItemResponse toListItemResponse(Institute institute) {
        return new InstituteListItemResponse(
                institute.getId(),
                institute.getName(),
                institute.getCode(),
                institute.getEmail(),
                institute.getPhone(),
                institute.getStatus(),
                institute.getCreatedAt()
        );
    }

    public PaginatedInstituteResponse toPaginatedResponse(Page<Institute> page) {
        return new PaginatedInstituteResponse(
                page.getContent().stream().map(this::toListItemResponse).toList(),
                page.getNumber(),
                page.getSize(),
                page.getTotalElements(),
                page.getTotalPages(),
                page.isLast()
        );
    }
}

