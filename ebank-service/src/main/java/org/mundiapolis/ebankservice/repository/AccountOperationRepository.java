package org.mundiapolis.ebankservice.repository;

import org.mundiapolis.ebankservice.entities.AccountOperation;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.List;

public interface AccountOperationRepository extends JpaRepository<AccountOperation, Long> {
    List<AccountOperation> findByAccountIdOrderByOperationDateDesc(String accountId);

    List<AccountOperation> findByAccountIdAndOperationDateGreaterThanEqualAndOperationDateLessThanOrderByOperationDateAsc(
            String accountId, LocalDateTime startInclusive, LocalDateTime endExclusive);

    List<AccountOperation> findByOperationDateGreaterThanEqualAndOperationDateLessThanOrderByOperationDateAsc(
            LocalDateTime startInclusive, LocalDateTime endExclusive);

    List<AccountOperation> findByAccountIdAndOperationDateGreaterThanEqualOrderByOperationDateAsc(
            String accountId, LocalDateTime startInclusive);

    /** File d'attente des evenements a publier dans Kafka. */
    List<AccountOperation> findTop500ByPublishedFalseOrderByIdAsc();
}
