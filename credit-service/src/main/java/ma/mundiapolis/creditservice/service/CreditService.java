package ma.mundiapolis.creditservice.service;

import lombok.AllArgsConstructor;
import ma.mundiapolis.creditservice.dto.CreditStatsResponse;
import ma.mundiapolis.creditservice.entities.Credit;
import ma.mundiapolis.creditservice.entities.CreditChannel;
import ma.mundiapolis.creditservice.entities.CreditStatus;
import ma.mundiapolis.creditservice.repository.CreditRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.Year;
import java.util.List;
import java.util.Locale;
import java.util.NoSuchElementException;
import java.util.Optional;
import java.util.UUID;

@Service
@AllArgsConstructor
public class CreditService {
    private final CreditRepository creditRepository;

    @Transactional
    public Credit saveCredit(Credit credit) {
        CreditChannel channel = credit.getChannel() != null ? credit.getChannel() : CreditChannel.ANGULAR;
        return submitCreditRequest(
                credit.getCustomerId(),
                credit.getAmount(),
                credit.getDuration(),
                credit.getType(),
                channel
        );
    }

    /**
     * Point de validation unique pour les deux canaux (Angular et Telegram via MCP).
     */
    @Transactional
    public Credit submitCreditRequest(Long customerId,
                                      double amount,
                                      Integer duration,
                                      String type,
                                      CreditChannel channel) {
        return submitCreditRequest(customerId, amount, duration, type, channel, null);
    }

    /** Avec une cle d'idempotence, une confirmation rejouee renvoie la demande deja creee. */
    @Transactional
    public Credit submitCreditRequest(Long customerId,
                                      double amount,
                                      Integer duration,
                                      String type,
                                      CreditChannel channel,
                                      String idempotencyKey) {
        if (idempotencyKey != null) {
            Optional<Credit> existing = creditRepository.findByIdempotencyKey(idempotencyKey);
            if (existing.isPresent()) {
                return existing.get();
            }
        }
        if (customerId == null || customerId <= 0) {
            throw new IllegalArgumentException("Identifiant client invalide.");
        }
        if (amount <= 0) {
            throw new IllegalArgumentException("Le montant du crédit doit être strictement positif.");
        }
        if (duration == null || duration <= 0 || duration > 360) {
            throw new IllegalArgumentException("La durée du crédit doit être comprise entre 1 et 360 mois.");
        }

        String normalizedType = (type == null || type.isBlank()) ? "CREDIT_CONSOMMATION" : type.trim().toUpperCase(Locale.ROOT);
        CreditChannel effectiveChannel = channel != null ? channel : CreditChannel.ANGULAR;

        Credit entity = Credit.builder()
                .reference(generateUniqueReference())
                .customerId(customerId)
                .amount(round2(amount))
                .duration(duration)
                .type(normalizedType)
                .status(CreditStatus.EN_ATTENTE.name())
                .channel(effectiveChannel)
                .createdAt(LocalDateTime.now())
                .idempotencyKey(idempotencyKey)
                .build();

        return creditRepository.save(entity);
    }

    public List<Credit> getAllCredits() {
        return creditRepository.findAllByOrderByCreatedAtDesc();
    }

    public List<Credit> getCreditsByPeriod(LocalDate from, LocalDate to, String status) {
        List<Credit> base;
        if (from != null || to != null) {
            LocalDateTime start = (from != null ? from : LocalDate.of(2000, 1, 1)).atStartOfDay();
            LocalDateTime endExclusive = (to != null ? to.plusDays(1) : LocalDate.of(2100, 1, 1)).atStartOfDay();
            base = creditRepository.findByCreatedAtGreaterThanEqualAndCreatedAtLessThanOrderByCreatedAtDesc(start, endExclusive);
        } else {
            base = creditRepository.findAllByOrderByCreatedAtDesc();
        }
        if (status != null && !status.isBlank()) {
            String target = normalizeStatus(status);
            return base.stream().filter(c -> target.equalsIgnoreCase(c.getStatus())).toList();
        }
        return base;
    }

    public List<Credit> getCreditsByCustomerId(Long customerId) {
        if (customerId == null || customerId <= 0) {
            throw new IllegalArgumentException("Identifiant client invalide.");
        }
        return creditRepository.findByCustomerIdOrderByCreatedAtDesc(customerId);
    }

    public Credit getCreditById(Long id) {
        return creditRepository.findById(id)
                .orElseThrow(() -> new NoSuchElementException("Demande de crédit introuvable (id=" + id + ")"));
    }

    public Credit getCreditByReference(String reference) {
        if (reference == null || reference.isBlank()) {
            throw new IllegalArgumentException("Référence de demande requise.");
        }
        return creditRepository.findByReferenceIgnoreCase(reference.trim())
                .orElseThrow(() -> new NoSuchElementException("Demande de crédit introuvable : " + reference));
    }

    @Transactional
    public Credit decideCredit(Long id, String rawDecision, String reason) {
        Credit credit = getCreditById(id);

        if (!CreditStatus.EN_ATTENTE.name().equalsIgnoreCase(credit.getStatus())) {
            throw new IllegalStateException(
                    "Cette demande (" + credit.getReference() + ") a déjà été traitée (" + credit.getStatus() + ") et conserve sa décision.");
        }

        String decision = normalizeDecision(rawDecision);
        if (CreditStatus.REFUSEE.name().equals(decision) && (reason == null || reason.isBlank())) {
            throw new IllegalArgumentException("Un motif est obligatoire pour refuser une demande de crédit.");
        }

        credit.setStatus(decision);
        credit.setDecisionReason(reason != null && !reason.isBlank()
                ? reason.trim()
                : "Demande conforme aux critères d'octroi.");
        credit.setDecidedAt(LocalDateTime.now());
        return creditRepository.save(credit);
    }

    public CreditStatsResponse getStats(LocalDate from, LocalDate to) {
        List<Credit> credits = getCreditsByPeriod(from, to, null);

        long total = credits.size();
        long pending = credits.stream().filter(c -> CreditStatus.EN_ATTENTE.name().equalsIgnoreCase(c.getStatus())).count();
        long accepted = credits.stream().filter(c -> CreditStatus.ACCEPTEE.name().equalsIgnoreCase(c.getStatus())).count();
        long refused = credits.stream().filter(c -> CreditStatus.REFUSEE.name().equalsIgnoreCase(c.getStatus())).count();
        long angular = credits.stream().filter(c -> c.getChannel() == CreditChannel.ANGULAR || c.getChannel() == null).count();
        long telegram = credits.stream().filter(c -> c.getChannel() == CreditChannel.TELEGRAM).count();

        List<Long> decisionMinutes = credits.stream()
                .filter(c -> c.getCreatedAt() != null && c.getDecidedAt() != null)
                .map(c -> Math.max(0L, Duration.between(c.getCreatedAt(), c.getDecidedAt()).toMinutes()))
                .toList();

        double avgMinutes = decisionMinutes.isEmpty()
                ? 0.0
                : round2(decisionMinutes.stream().mapToLong(Long::longValue).average().orElse(0.0));
        double avgHours = round2(avgMinutes / 60.0);

        return new CreditStatsResponse(
                total,
                pending,
                accepted,
                refused,
                angular,
                telegram,
                avgHours,
                avgMinutes,
                from != null ? from.toString() : null,
                to != null ? to.toString() : null
        );
    }

    public void deleteClient(Long id) {
        creditRepository.deleteById(id);
    }

    @Transactional
    public Credit updateCredit(Long id, Credit credit) {
        Credit existingCredit = getCreditById(id);
        if (!CreditStatus.EN_ATTENTE.name().equalsIgnoreCase(existingCredit.getStatus())) {
            throw new IllegalStateException("Une demande déjà traitée ne peut plus être modifiée.");
        }
        existingCredit.setCustomerId(credit.getCustomerId());
        existingCredit.setAmount(round2(credit.getAmount()));
        existingCredit.setDuration(credit.getDuration());
        if (credit.getType() != null && !credit.getType().isBlank()) {
            existingCredit.setType(credit.getType().trim().toUpperCase(Locale.ROOT));
        }
        return creditRepository.save(existingCredit);
    }

    private String generateUniqueReference() {
        String prefix = "CRD-" + Year.now().getValue() + "-";
        for (int attempt = 0; attempt < 5; attempt++) {
            String candidate = prefix + UUID.randomUUID().toString().substring(0, 8).toUpperCase(Locale.ROOT);
            if (creditRepository.findByReferenceIgnoreCase(candidate).isEmpty()) {
                return candidate;
            }
        }
        return prefix + UUID.randomUUID().toString().replace("-", "").substring(0, 10).toUpperCase(Locale.ROOT);
    }

    private String normalizeDecision(String raw) {
        if (raw == null || raw.isBlank()) {
            throw new IllegalArgumentException("Décision requise (ACCEPTEE ou REFUSEE).");
        }
        String upper = raw.trim().toUpperCase(Locale.ROOT)
                .replace("É", "E")
                .replace("È", "E");
        return switch (upper) {
            case "ACCEPTEE", "ACCEPTER", "ACCEPTED", "APPROUVEE", "APPROVED" -> CreditStatus.ACCEPTEE.name();
            case "REFUSEE", "REFUSER", "REFUSED", "REJECTED", "REJETEE" -> CreditStatus.REFUSEE.name();
            default -> throw new IllegalArgumentException("Décision invalide (attendu : ACCEPTEE ou REFUSEE) : " + raw);
        };
    }

    private String normalizeStatus(String raw) {
        String upper = raw.trim().toUpperCase(Locale.ROOT).replace("É", "E");
        return switch (upper) {
            case "EN_ATTENTE", "PENDING" -> CreditStatus.EN_ATTENTE.name();
            case "ACCEPTEE", "ACCEPTED" -> CreditStatus.ACCEPTEE.name();
            case "REFUSEE", "REFUSED", "REJECTED" -> CreditStatus.REFUSEE.name();
            default -> upper;
        };
    }

    private double round2(double value) {
        return Math.round(value * 100.0) / 100.0;
    }
}
