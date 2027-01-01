package org.mundiapolis.relevesservice.service;

import org.mundiapolis.relevesservice.batch.MonthlyStatementItemWriter;
import org.mundiapolis.relevesservice.dto.BatchGenerationResponse;
import org.mundiapolis.relevesservice.repository.MonthlyStatementRepository;
import org.springframework.batch.core.job.Job;
import org.springframework.batch.core.job.JobExecution;
import org.springframework.batch.core.job.parameters.JobParameters;
import org.springframework.batch.core.job.parameters.JobParametersBuilder;
import org.springframework.batch.core.launch.JobOperator;
import org.springframework.batch.core.step.StepExecution;
import org.springframework.stereotype.Service;

import java.time.YearMonth;
import java.time.format.DateTimeParseException;

@Service
public class StatementJobService {
    private final JobOperator jobOperator;
    private final Job monthlyStatementJob;
    private final MonthlyStatementRepository statementRepository;

    public StatementJobService(JobOperator jobOperator,
                               Job monthlyStatementJob,
                               MonthlyStatementRepository statementRepository) {
        this.jobOperator = jobOperator;
        this.monthlyStatementJob = monthlyStatementJob;
        this.statementRepository = statementRepository;
    }

    public BatchGenerationResponse runMonthlyJob(String rawMonth) {
        YearMonth ym = parseMonth(rawMonth);
        String month = ym.toString();

        JobParameters params = new JobParametersBuilder()
                .addString("month", month)
                .addLong("runTimestamp", System.currentTimeMillis())
                .toJobParameters();

        try {
            JobExecution execution = jobOperator.start(monthlyStatementJob, params);
            long readCount = 0L;
            long createdCount = 0L;
            long skippedCount = 0L;

            for (StepExecution stepExecution : execution.getStepExecutions()) {
                readCount += stepExecution.getReadCount();
                createdCount += stepExecution.getExecutionContext().getLong(MonthlyStatementItemWriter.CREATED_COUNT_KEY, 0L);
                skippedCount += stepExecution.getExecutionContext().getLong(MonthlyStatementItemWriter.SKIPPED_DUPLICATES_KEY, 0L);
            }

            long totalForMonth = statementRepository.countByStatementMonth(month);
            return new BatchGenerationResponse(
                    month,
                    execution.getStatus().toString(),
                    execution.getId(),
                    readCount,
                    createdCount,
                    skippedCount,
                    totalForMonth
            );
        } catch (Exception e) {
            throw new RuntimeException("Erreur lors de l'exécution du job Spring Batch pour le mois " + month + " : " + e.getMessage(), e);
        }
    }

    private YearMonth parseMonth(String rawMonth) {
        if (rawMonth == null || rawMonth.isBlank()) {
            return YearMonth.now().minusMonths(1);
        }
        try {
            return YearMonth.parse(rawMonth.trim());
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException("Format de mois invalide (attendu YYYY-MM, ex: 2026-12) : " + rawMonth);
        }
    }
}
