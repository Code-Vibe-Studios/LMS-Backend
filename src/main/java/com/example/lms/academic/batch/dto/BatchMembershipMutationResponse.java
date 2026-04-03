package com.example.lms.academic.batch.dto;

import java.util.List;

public record BatchMembershipMutationResponse(
        Long batchId,
        int addedCount,
        int skippedCount,
        int removedCount,
        List<Long> addedIds,
        List<Long> skippedIds,
        List<Long> removedIds,
        String message
) {
}
