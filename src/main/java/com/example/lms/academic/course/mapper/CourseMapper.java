package com.example.lms.academic.course.mapper;

import com.example.lms.academic.course.dto.CourseResponse;
import com.example.lms.academic.course.dto.CourseSummaryResponse;
import com.example.lms.academic.course.dto.CreateCourseRequest;
import com.example.lms.academic.course.dto.UpdateCourseRequest;
import com.example.lms.academic.course.entity.Course;
import com.example.lms.institute.entity.Institute;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

@Component
public class CourseMapper {

    public Course toEntity(CreateCourseRequest request, Institute institute) {
        return Course.builder()
                .institute(institute)
                .title(request.title().trim())
                .description(request.description().trim())
                .category(request.category().trim())
                .thumbnailUrl(normalizeNullable(request.thumbnailUrl()))
                .status(request.status())
                .build();
    }

    public void applyUpdates(Course course, UpdateCourseRequest request) {
        if (request.title() != null) {
            course.setTitle(request.title().trim());
        }
        if (request.description() != null) {
            course.setDescription(request.description().trim());
        }
        if (request.category() != null) {
            course.setCategory(request.category().trim());
        }
        if (request.thumbnailUrl() != null) {
            course.setThumbnailUrl(normalizeNullable(request.thumbnailUrl()));
        }
        if (request.status() != null) {
            course.setStatus(request.status());
        }
    }

    public CourseResponse toResponse(Course course) {
        return new CourseResponse(
                course.getId(),
                course.getTitle(),
                course.getDescription(),
                course.getCategory(),
                course.getThumbnailUrl(),
                course.getStatus(),
                course.getCreatedAt(),
                course.getUpdatedAt()
        );
    }

    public CourseSummaryResponse toSummaryResponse(Course course) {
        return new CourseSummaryResponse(
                course.getId(),
                course.getTitle(),
                course.getCategory(),
                course.getStatus()
        );
    }

    private String normalizeNullable(String value) {
        return StringUtils.hasText(value) ? value.trim() : null;
    }
}
