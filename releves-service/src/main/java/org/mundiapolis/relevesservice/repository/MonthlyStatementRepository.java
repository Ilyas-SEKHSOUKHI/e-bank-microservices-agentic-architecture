package org.mundiapolis.relevesservice.repository;

import org.mundiapolis.relevesservice.entities.MonthlyStatement;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface MonthlyStatementRepository extends JpaRepository<MonthlyStatement, Long> {
    Optional<MonthlyStatement> findByAccountIdAndStatementMonth(String accountId, String statementMonth);

    boolean existsByAccountIdAndStatementMonth(String accountId, String statementMonth);

    List<MonthlyStatement> findAllByOrderByStatementMonthDescGeneratedAtDesc();

    List<MonthlyStatement> findByStatementMonthOrderByCustomerIdAscAccountIdAsc(String statementMonth);

    List<MonthlyStatement> findByCustomerIdOrderByStatementMonthDescGeneratedAtDesc(Long customerId);

    List<MonthlyStatement> findByCustomerIdAndStatementMonthOrderByGeneratedAtDesc(Long customerId, String statementMonth);

    long countByStatementMonth(String statementMonth);
}
