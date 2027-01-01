package org.mundiapolis.relevesservice.batch;

import org.mundiapolis.relevesservice.entities.MonthlyStatement;
import org.mundiapolis.relevesservice.repository.MonthlyStatementRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.batch.core.listener.StepExecutionListener;
import org.springframework.batch.core.step.StepExecution;
import org.springframework.batch.infrastructure.item.Chunk;
import org.springframework.batch.infrastructure.item.ItemWriter;

/**
 * ItemWriter Spring Batch : enregistre les relevés en garantissant l'unicité stricte
 * par couple (accountId, statementMonth). Relancer le job sur un même mois ne crée aucun doublon.
 */
public class MonthlyStatementItemWriter implements ItemWriter<MonthlyStatement>, StepExecutionListener {
    private static final Logger log = LoggerFactory.getLogger(MonthlyStatementItemWriter.class);
    public static final String CREATED_COUNT_KEY = "createdCount";
    public static final String SKIPPED_DUPLICATES_KEY = "skippedDuplicatesCount";

    private final MonthlyStatementRepository statementRepository;
    private StepExecution stepExecution;

    public MonthlyStatementItemWriter(MonthlyStatementRepository statementRepository) {
        this.statementRepository = statementRepository;
    }

    @Override
    public void beforeStep(StepExecution stepExecution) {
        this.stepExecution = stepExecution;
        stepExecution.getExecutionContext().putLong(CREATED_COUNT_KEY, 0L);
        stepExecution.getExecutionContext().putLong(SKIPPED_DUPLICATES_KEY, 0L);
    }

    @Override
    public void write(Chunk<? extends MonthlyStatement> chunk) {
        long created = stepExecution != null ? stepExecution.getExecutionContext().getLong(CREATED_COUNT_KEY, 0L) : 0L;
        long skipped = stepExecution != null ? stepExecution.getExecutionContext().getLong(SKIPPED_DUPLICATES_KEY, 0L) : 0L;

        for (MonthlyStatement statement : chunk.getItems()) {
            boolean alreadyExists = statementRepository.existsByAccountIdAndStatementMonth(
                    statement.getAccountId(), statement.getStatementMonth());
            if (alreadyExists) {
                skipped++;
                log.info("Spring Batch ItemWriter: relevé déjà existant pour compte={} mois={} (ignoré, 0 doublon).",
                        statement.getAccountId(), statement.getStatementMonth());
            } else {
                statementRepository.save(statement);
                created++;
                log.info("Spring Batch ItemWriter: relevé enregistré pour compte={} mois={} (ouverture={}, clôture={}).",
                        statement.getAccountId(), statement.getStatementMonth(),
                        statement.getOpeningBalance(), statement.getClosingBalance());
            }
        }

        if (stepExecution != null) {
            stepExecution.getExecutionContext().putLong(CREATED_COUNT_KEY, created);
            stepExecution.getExecutionContext().putLong(SKIPPED_DUPLICATES_KEY, skipped);
        }
    }
}
