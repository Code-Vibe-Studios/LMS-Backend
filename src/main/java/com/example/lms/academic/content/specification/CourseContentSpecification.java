package com.example.lms.academic.content.specification;

import com.example.lms.academic.batch.entity.BatchStudent;
import com.example.lms.academic.batch.entity.BatchTeacher;
import com.example.lms.academic.content.entity.CourseContent;
import com.example.lms.academic.content.enums.CourseContentStatus;
import com.example.lms.academic.content.enums.CourseContentType;
import java.util.ArrayList;
import java.util.List;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.util.StringUtils;

public final class CourseContentSpecification {

    private CourseContentSpecification() {
    }

    public static Specification<CourseContent> teacherAccessible(
            Long instituteId,
            Long teacherId,
            Long batchId,
            Long courseId,
            CourseContentStatus status,
            CourseContentType contentType,
            Long uploadedBy,
            String titleSearch) {
        return (root, query, builder) -> {
            query.distinct(true);

            List<jakarta.persistence.criteria.Predicate> predicates = new ArrayList<>();
            predicates.add(builder.equal(root.get("institute").get("id"), instituteId));
            predicates.add(builder.isFalse(root.get("deleted")));
            predicates.add(builder.or(
                    builder.isTrue(root.get("uploadCompleted")),
                    builder.equal(root.get("contentType"), CourseContentType.OTHER)));

            if (batchId != null) {
                predicates.add(builder.equal(root.get("batch").get("id"), batchId));
            }
            if (courseId != null) {
                predicates.add(builder.equal(root.get("course").get("id"), courseId));
            }
            if (status != null) {
                predicates.add(builder.equal(root.get("status"), status));
            }
            if (contentType != null) {
                predicates.add(builder.equal(root.get("contentType"), contentType));
            }
            if (uploadedBy != null) {
                predicates.add(builder.equal(root.get("uploadedByUser").get("id"), uploadedBy));
            }
            if (StringUtils.hasText(titleSearch)) {
                predicates.add(builder.like(
                        builder.lower(root.get("title")),
                        "%" + titleSearch.trim().toLowerCase() + "%"));
            }

            var assignment = query.subquery(Long.class);
            var batchTeacher = assignment.from(BatchTeacher.class);
            assignment.select(batchTeacher.get("id"))
                    .where(
                            builder.equal(batchTeacher.get("batch").get("id"), root.get("batch").get("id")),
                            builder.equal(batchTeacher.get("teacher").get("id"), teacherId)
                    );
            predicates.add(builder.exists(assignment));

            return builder.and(predicates.toArray(jakarta.persistence.criteria.Predicate[]::new));
        };
    }

    public static Specification<CourseContent> studentAccessible(
            Long instituteId,
            Long studentId,
            Long batchId,
            Long courseId,
            String titleSearch) {
        return (root, query, builder) -> {
            query.distinct(true);

            List<jakarta.persistence.criteria.Predicate> predicates = new ArrayList<>();
            predicates.add(builder.equal(root.get("institute").get("id"), instituteId));
            predicates.add(builder.isFalse(root.get("deleted")));
            predicates.add(builder.equal(root.get("status"), CourseContentStatus.PUBLISHED));
            predicates.add(builder.or(
                    builder.isTrue(root.get("uploadCompleted")),
                    builder.equal(root.get("contentType"), CourseContentType.OTHER)));

            if (batchId != null) {
                predicates.add(builder.equal(root.get("batch").get("id"), batchId));
            }
            if (courseId != null) {
                predicates.add(builder.equal(root.get("course").get("id"), courseId));
            }
            if (StringUtils.hasText(titleSearch)) {
                predicates.add(builder.like(
                        builder.lower(root.get("title")),
                        "%" + titleSearch.trim().toLowerCase() + "%"));
            }

            var assignment = query.subquery(Long.class);
            var batchStudent = assignment.from(BatchStudent.class);
            assignment.select(batchStudent.get("id"))
                    .where(
                            builder.equal(batchStudent.get("batch").get("id"), root.get("batch").get("id")),
                            builder.equal(batchStudent.get("student").get("id"), studentId)
                    );
            predicates.add(builder.exists(assignment));

            return builder.and(predicates.toArray(jakarta.persistence.criteria.Predicate[]::new));
        };
    }
}
