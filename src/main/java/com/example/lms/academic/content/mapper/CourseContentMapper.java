package com.example.lms.academic.content.mapper;

import com.example.lms.academic.content.dto.CourseContentListResponse;
import com.example.lms.academic.content.dto.CourseContentResponse;
import com.example.lms.academic.content.entity.CourseContent;
import com.example.lms.academic.content.entity.StudentContentProgress;
import java.util.Map;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Component;

@Component
public class CourseContentMapper {

    public CourseContentResponse toResponse(CourseContent content) {
        return toResponse(content, null);
    }

    public CourseContentResponse toResponse(CourseContent content, StudentContentProgress progress) {
        Integer progressPercent = progress != null ? progress.getProgressPercent() : null;
        Boolean completed = progress != null ? progress.isCompleted() : null;

        return new CourseContentResponse(
                content.getId(),
                content.getCourse().getId(),
                content.getCourse().getTitle(),
                content.getBatch().getId(),
                content.getBatch().getName(),
                content.getTitle(),
                content.getDescription(),
                content.getContentType(),
                content.getFileName(),
                content.getOriginalFileName(),
                content.getContentTypeMime(),
                content.getFileSize(),
                content.getStorageProvider(),
                content.getDurationSeconds(),
                content.getThumbnailUrl(),
                content.getExternalUrl(),
                content.getOrderIndex(),
                content.getStatus(),
                content.isUploadCompleted(),
                content.getUploadedByUser().getId(),
                content.getUploadedByUser().getFirstName() + " " + content.getUploadedByUser().getLastName(),
                progressPercent,
                completed,
                progress != null ? progress.getLastAccessedAt() : null,
                content.getCreatedAt(),
                content.getUpdatedAt()
        );
    }

    public CourseContentListResponse toListResponse(
            Page<CourseContent> page,
            Map<Long, StudentContentProgress> progressByContentId) {
        return new CourseContentListResponse(
                page.getContent().stream()
                        .map(content -> toResponse(content, progressByContentId.get(content.getId())))
                        .toList(),
                page.getNumber(),
                page.getSize(),
                page.getTotalElements(),
                page.getTotalPages(),
                page.isLast()
        );
    }
}
