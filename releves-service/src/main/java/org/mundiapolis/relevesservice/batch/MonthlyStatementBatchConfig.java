package org.mundiapolis.relevesservice.batch;

import org.mundiapolis.relevesservice.dto.AccountMonthlyActivityDto;
import org.mundiapolis.relevesservice.entities.MonthlyStatement;
import org.mundiapolis.relevesservice.feign.EbankRestClient;
import org.mundiapolis.relevesservice.repository.MonthlyStatementRepository;
import org.springframework.batch.core.configuration.annotation.StepScope;
import org.springframework.batch.core.job.Job;
import org.springframework.batch.core.job.builder.JobBuilder;
import org.springframework.batch.core.repository.JobRepository;
import org.springframework.batch.core.step.Step;
import org.springframework.batch.core.step.builder.StepBuilder;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.transaction.PlatformTransactionManager;

@Configuration
public class MonthlyStatementBatchConfig {

    @Bean
    @StepScope
    public MonthlyAccountItemReader monthlyAccountItemReader(
            EbankRestClient ebankRestClient,
            @Value("#{jobParameters['month']}") String month) {
        return new MonthlyAccountItemReader(ebankRestClient, month);
    }

    @Bean
    public MonthlyStatementItemProcessor monthlyStatementItemProcessor() {
        return new MonthlyStatementItemProcessor();
    }

    @Bean
    @StepScope
    public MonthlyStatementItemWriter monthlyStatementItemWriter(MonthlyStatementRepository repository) {
        return new MonthlyStatementItemWriter(repository);
    }

    @Bean
    public Step generateMonthlyStatementsStep(
            JobRepository jobRepository,
            PlatformTransactionManager transactionManager,
            MonthlyAccountItemReader reader,
            MonthlyStatementItemProcessor processor,
            MonthlyStatementItemWriter writer) {
        return new StepBuilder("generateMonthlyStatementsStep", jobRepository)
                .<AccountMonthlyActivityDto, MonthlyStatement>chunk(10)
                .transactionManager(transactionManager)
                .reader(reader)
                .processor(processor)
                .writer(writer)
                .listener(writer)
                .build();
    }

    @Bean
    public Job monthlyStatementJob(JobRepository jobRepository, Step generateMonthlyStatementsStep) {
        return new JobBuilder("monthlyStatementJob", jobRepository)
                .start(generateMonthlyStatementsStep)
                .build();
    }
}
