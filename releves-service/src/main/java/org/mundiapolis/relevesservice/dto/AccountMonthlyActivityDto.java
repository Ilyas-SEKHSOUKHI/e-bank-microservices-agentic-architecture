package org.mundiapolis.relevesservice.dto;

import java.util.List;

public record AccountMonthlyActivityDto(
        String accountId,
        long customerId,
        String accountType,
        String statementMonth,
        double currentBalance,
        double netChangeAfterMonth,
        List<AccountOperationDto> operations
) {
}
