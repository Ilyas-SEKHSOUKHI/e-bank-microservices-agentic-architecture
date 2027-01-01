package org.mundiapolis.ebankservice.dto;

import org.mundiapolis.ebankservice.entities.AccountOperation;

import java.util.List;

public record AccountMonthlyActivity(
        String accountId,
        long customerId,
        String accountType,
        String statementMonth,
        double currentBalance,
        double netChangeAfterMonth,
        List<AccountOperation> operations
) {
}
