package com.example.lms.academic.assessment.specification;

import com.example.lms.academic.assessment.entity.Assessment;
import com.example.lms.academic.assessment.enums.AssessmentStatus;
import com.example.lms.academic.assessment.enums.AssessmentType;
import com.example.lms.academic.batch.entity.BatchTeacher;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Subquery;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.util.StringUtils;

public final class AssessmentSpecification {

    private AssessmentSpecification() {
    }

    public static Specification<Assessment> teacherAssessmentFilter(
            Long instituteId,
            Long teacherId,
            Long courseId,
            Long batchId,
            AssessmentStatus status,
            AssessmentType assessmentType,
            Instant fromDate,
            Instant toDate,
            String search) {
        return (root, query, builder) -> {
            if (!Long.class.equals(query.getResultType()) && !long.class.equals(query.getResultType())) {
                root.fetch("institute");
                root.fetch("course");
                root.fetch("batch");
                root.fetch("createdByUser");
                query.distinct(true);
            }

            List<Predicate> predicates = new ArrayList<>();
            predicates.add(builder.equal(root.get("institute").get("id"), instituteId));
            predicates.add(builder.equal(root.get("createdByUser").get("id"), teacherId));

            Subquery<Long> teacherBatchSubquery = query.subquery(Long.class);
            var batchTeacherRoot = teacherBatchSubquery.from(BatchTeacher.class);
            teacherBatchSubquery.select(batchTeacherRoot.get("batch").get("id"));
            teacherBatchSubquery.where(
                    builder.equal(batchTeacherRoot.get("teacher").get("id"), teacherId),
                    builder.equal(batchTeacherRoot.get("batch").get("institute").get("id"), instituteId)
            );
            predicates.add(root.get("batch").get("id").in(teacherBatchSubquery));

            if (courseId != null) {
                predicates.add(builder.equal(root.get("course").get("id"), courseId));
            }
            if (batchId != null) {
                predicates.add(builder.equal(root.get("batch").get("id"), batchId));
            }
            if (status != null) {
                predicates.add(builder.equal(root.get("status"), status));
            }
            if (assessmentType != null) {
                predicates.add(builder.equal(root.get("type"), assessmentType));
            }
            if (fromDate != null) {
                predicates.add(builder.greaterThanOrEqualTo(root.get("startAt"), fromDate));
            }
            if (toDate != null) {
                predicates.add(builder.lessThanOrEqualTo(root.get("startAt"), toDate));
            }
            if (StringUtils.hasText(search)) {
                predicates.add(builder.like(
                        builder.lower(root.get("title")),
                        "%" + search.trim().toLowerCase() + "%"));
            }

            return builder.and(predicates.toArray(new Predicate[0]));
        };
    }
}
