package org.mundiapolis.relevesservice.dto;

public record BatchGenerationResponse(
        String month,
        String jobStatus,
        Long jobExecutionId,
        long readCount,
        long createdCount,
        long skippedDuplicatesCount,
        long totalStatementsForMonth
) {
}
