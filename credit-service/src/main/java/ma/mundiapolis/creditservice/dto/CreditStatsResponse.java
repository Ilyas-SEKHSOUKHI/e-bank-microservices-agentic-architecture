package ma.mundiapolis.creditservice.dto;

public record CreditStatsResponse(
        long totalCount,
        long pendingCount,
        long acceptedCount,
        long refusedCount,
        long angularCount,
        long telegramCount,
        double averageDecisionDelayHours,
        double averageDecisionDelayMinutes,
        String fromDate,
        String toDate
) {
}
