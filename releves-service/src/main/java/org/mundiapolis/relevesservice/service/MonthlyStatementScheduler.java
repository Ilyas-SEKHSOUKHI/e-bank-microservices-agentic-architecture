package org.mundiapolis.relevesservice.service;

import org.mundiapolis.relevesservice.dto.BatchGenerationResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.YearMonth;

/**
 * Planification mensuelle automatique du traitement Spring Batch des relevés bancaires.
 */
@Component
public class MonthlyStatementScheduler {
    private static final Logger log = LoggerFactory.getLogger(MonthlyStatementScheduler.class);

    private final StatementJobService statementJobService;

    public MonthlyStatementScheduler(StatementJobService statementJobService) {
        this.statementJobService = statementJobService;
    }

    @Scheduled(cron = "${releves.batch.cron:0 0 2 1 * ?}")
    public void generatePreviousMonthStatements() {
        String previousMonth = YearMonth.now().minusMonths(1).toString();
        log.info("Déclenchement planifié du job mensuel de relevés pour le mois {}", previousMonth);
        try {
            BatchGenerationResponse result = statementJobService.runMonthlyJob(previousMonth);
            log.info("Job mensuel terminé [{}]: créés={}, doublons ignorés={}",
                    result.month(), result.createdCount(), result.skippedDuplicatesCount());
        } catch (Exception e) {
            log.error("Échec du job mensuel planifié pour {} : {}", previousMonth, e.getMessage());
        }
    }
}
