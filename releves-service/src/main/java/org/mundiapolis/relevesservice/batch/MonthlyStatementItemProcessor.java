package org.mundiapolis.relevesservice.batch;

import org.mundiapolis.relevesservice.dto.AccountMonthlyActivityDto;
import org.mundiapolis.relevesservice.dto.AccountOperationDto;
import org.mundiapolis.relevesservice.entities.MonthlyStatement;
import org.mundiapolis.relevesservice.entities.StatementOperationLine;
import org.springframework.batch.infrastructure.item.ItemProcessor;

import java.time.LocalDateTime;

/**
 * ItemProcessor Spring Batch : calcule les totaux (crédits, débits) ainsi que les soldes
 * d'ouverture et de clôture, puis prépare un relevé mensuel par compte.
 */
public class MonthlyStatementItemProcessor implements ItemProcessor<AccountMonthlyActivityDto, MonthlyStatement> {

    @Override
    public MonthlyStatement process(AccountMonthlyActivityDto item) {
        if (item == null || item.operations() == null || item.operations().isEmpty()) {
            return null;
        }

        double totalCredits = 0.0;
        double totalDebits = 0.0;

        for (AccountOperationDto op : item.operations()) {
            if ("CREDIT".equalsIgnoreCase(op.type())) {
                totalCredits += op.amount();
            } else if ("DEBIT".equalsIgnoreCase(op.type())) {
                totalDebits += op.amount();
            }
        }

        totalCredits = round2(totalCredits);
        totalDebits = round2(totalDebits);

        // Solde de clôture à la fin du mois = solde actuel - variation nette des opérations ultérieures au mois
        double closingBalance = round2(item.currentBalance() - item.netChangeAfterMonth());
        // Solde d'ouverture en début de mois = clôture - (crédits du mois - débits du mois)
        double openingBalance = round2(closingBalance - (totalCredits - totalDebits));

        MonthlyStatement statement = MonthlyStatement.builder()
                .accountId(item.accountId())
                .customerId(item.customerId())
                .accountType(item.accountType())
                .statementMonth(item.statementMonth())
                .openingBalance(openingBalance)
                .closingBalance(closingBalance)
                .totalCredits(totalCredits)
                .totalDebits(totalDebits)
                .operationCount(item.operations().size())
                .generatedAt(LocalDateTime.now())
                .build();

        for (AccountOperationDto op : item.operations()) {
            statement.addOperation(StatementOperationLine.builder()
                    .sourceOperationId(op.id())
                    .operationDate(op.operationDate())
                    .type(op.type())
                    .amount(round2(op.amount()))
                    .description(op.description())
                    .build());
        }

        return statement;
    }

    private double round2(double value) {
        return Math.round(value * 100.0) / 100.0;
    }
}
