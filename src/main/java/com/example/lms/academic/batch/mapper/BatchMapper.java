package com.example.lms.academic.batch.mapper;

import com.example.lms.academic.batch.dto.BatchResponse;
import com.example.lms.academic.batch.dto.CreateBatchRequest;
import com.example.lms.academic.batch.entity.Batch;
import com.example.lms.academic.course.entity.Course;
import com.example.lms.academic.course.mapper.CourseMapper;
import com.example.lms.institute.entity.Institute;
import org.springframework.stereotype.Component;

@Component
public class BatchMapper {

    private final CourseMapper courseMapper;

    public BatchMapper(CourseMapper courseMapper) {
        this.courseMapper = courseMapper;
    }

    public Batch toEntity(CreateBatchRequest request, Institute institute, Course course) {
        return Batch.builder()
                .institute(institute)
                .course(course)
                .name(request.name().trim())
                .startDate(request.startDate())
                .endDate(request.endDate())
                .status(request.status())
                .build();
    }

    public BatchResponse toResponse(Batch batch, long teacherCount, long studentCount) {
        return new BatchResponse(
                batch.getId(),
                batch.getName(),
                batch.getStartDate(),
                batch.getEndDate(),
                batch.getStatus(),
                courseMapper.toSummaryResponse(batch.getCourse()),
                teacherCount,
                studentCount,
                batch.getCreatedAt(),
                batch.getUpdatedAt()
        );
    }
}
