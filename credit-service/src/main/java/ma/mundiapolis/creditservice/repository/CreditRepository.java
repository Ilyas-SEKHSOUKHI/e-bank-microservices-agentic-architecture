package ma.mundiapolis.creditservice.repository;

import ma.mundiapolis.creditservice.entities.Credit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface CreditRepository extends JpaRepository<Credit, Long> {
    List<Credit> findAllByOrderByCreatedAtDesc();

    List<Credit> findByCustomerIdOrderByCreatedAtDesc(Long customerId);

    Optional<Credit> findByReferenceIgnoreCase(String reference);

    Optional<Credit> findByIdempotencyKey(String idempotencyKey);

    List<Credit> findByCreatedAtGreaterThanEqualAndCreatedAtLessThanOrderByCreatedAtDesc(
            LocalDateTime startInclusive, LocalDateTime endExclusive);
}
