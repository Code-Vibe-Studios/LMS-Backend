package com.example.lms.academic.batch.mapper;

import com.example.lms.academic.batch.dto.BatchMembershipMutationResponse;
import com.example.lms.academic.batch.dto.BatchStudentResponse;
import com.example.lms.academic.batch.dto.BatchTeacherResponse;
import com.example.lms.academic.batch.entity.BatchStudent;
import com.example.lms.academic.batch.entity.BatchTeacher;
import com.example.lms.user.entity.User;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import org.springframework.stereotype.Component;

@Component
public class BatchMembershipMapper {

    public BatchTeacherResponse toTeacherResponse(BatchTeacher batchTeacher) {
        return new BatchTeacherResponse(
                batchTeacher.getId(),
                batchTeacher.getTeacher().getId(),
                fullName(batchTeacher.getTeacher()),
                batchTeacher.getTeacher().getEmail(),
                batchTeacher.getTeacher().getStatus()
        );
    }

    public BatchStudentResponse toStudentResponse(BatchStudent batchStudent) {
        return new BatchStudentResponse(
                batchStudent.getId(),
                batchStudent.getStudent().getId(),
                fullName(batchStudent.getStudent()),
                batchStudent.getStudent().getEmail(),
                batchStudent.getStudent().getStatus()
        );
    }

    public BatchMembershipMutationResponse toMutationResponse(
            Long batchId,
            Collection<Long> addedIds,
            Collection<Long> skippedIds,
            Collection<Long> removedIds,
            String message) {
        List<Long> added = toList(addedIds);
        List<Long> skipped = toList(skippedIds);
        List<Long> removed = toList(removedIds);

        return new BatchMembershipMutationResponse(
                batchId,
                added.size(),
                skipped.size(),
                removed.size(),
                added,
                skipped,
                removed,
                message
        );
    }

    private String fullName(User user) {
        return (user.getFirstName() + " " + user.getLastName()).trim();
    }

    private List<Long> toList(Collection<Long> ids) {
        return ids == null ? List.of() : List.copyOf(new ArrayList<>(ids));
    }
}
