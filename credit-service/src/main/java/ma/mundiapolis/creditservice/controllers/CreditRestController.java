package ma.mundiapolis.creditservice.controllers;

import lombok.AllArgsConstructor;
import ma.mundiapolis.creditservice.dto.CreditStatsResponse;
import ma.mundiapolis.creditservice.dto.DecisionRequest;
import ma.mundiapolis.creditservice.entities.Credit;
import ma.mundiapolis.creditservice.entities.CreditChannel;
import ma.mundiapolis.creditservice.exception.ForbiddenAccessException;
import ma.mundiapolis.creditservice.service.CreditService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;

@RestController
@AllArgsConstructor
public class CreditRestController {

    private final CreditService creditService;

    @GetMapping("/credits")
    public List<Credit> getAllCredits(
            @RequestParam(name = "from", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(name = "to", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(name = "status", required = false) String status,
            @RequestHeader(name = "X-User-Role", required = false) String role) {
        requireAdvisorIfRoleProvided(role, "Seul un conseiller peut consulter l'ensemble des demandes de crédit.");
        return creditService.getCreditsByPeriod(from, to, status);
    }

    @GetMapping("/credits/customer/{customerId}")
    public List<Credit> getCreditsByCustomer(
            @PathVariable Long customerId,
            @RequestHeader(name = "X-User-Role", required = false) String role,
            @RequestHeader(name = "X-Customer-Id", required = false) Long callerCustomerId) {
        enforceClientOwnership(role, callerCustomerId, customerId);
        return creditService.getCreditsByCustomerId(customerId);
    }

    @GetMapping("/credits/stats")
    public CreditStatsResponse getStats(
            @RequestParam(name = "from", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(name = "to", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestHeader(name = "X-User-Role", required = false) String role) {
        requireAdvisorIfRoleProvided(role, "Accès refusé : le tableau de bord est réservé aux conseillers.");
        return creditService.getStats(from, to);
    }

    @GetMapping("/credits/reference/{reference}")
    public Credit getCreditByReference(
            @PathVariable String reference,
            @RequestHeader(name = "X-User-Role", required = false) String role,
            @RequestHeader(name = "X-Customer-Id", required = false) Long callerCustomerId) {
        Credit credit = creditService.getCreditByReference(reference);
        enforceClientOwnership(role, callerCustomerId, credit.getCustomerId());
        return credit;
    }

    @GetMapping("/credits/{id}")
    public Credit getCreditById(
            @PathVariable Long id,
            @RequestHeader(name = "X-User-Role", required = false) String role,
            @RequestHeader(name = "X-Customer-Id", required = false) Long callerCustomerId) {
        Credit credit = creditService.getCreditById(id);
        enforceClientOwnership(role, callerCustomerId, credit.getCustomerId());
        return credit;
    }

    @PostMapping("/credits")
    @ResponseStatus(HttpStatus.CREATED)
    public Credit save(
            @RequestBody Credit credit,
            @RequestHeader(name = "X-User-Role", required = false) String role,
            @RequestHeader(name = "X-Customer-Id", required = false) Long callerCustomerId) {
        Long effectiveCustomerId = credit.getCustomerId();
        if (isClient(role)) {
            if (callerCustomerId == null) {
                throw new ForbiddenAccessException("Identifiant client requis pour déposer une demande.");
            }
            if (effectiveCustomerId != null && !effectiveCustomerId.equals(callerCustomerId)) {
                throw new ForbiddenAccessException("Vous ne pouvez pas déposer une demande pour un autre client.");
            }
            effectiveCustomerId = callerCustomerId;
        }
        return creditService.submitCreditRequest(
                effectiveCustomerId,
                credit.getAmount(),
                credit.getDuration(),
                credit.getType(),
                CreditChannel.ANGULAR // le canal TELEGRAM passe uniquement par l'outil MCP
        );
    }

    @PatchMapping("/credits/{id}/decision")
    public Credit decideCredit(
            @PathVariable Long id,
            @RequestBody DecisionRequest request,
            @RequestHeader(name = "X-User-Role", required = false) String role) {
        requireAdvisorIfRoleProvided(role, "Accès refusé : seul un conseiller peut accepter ou refuser une demande.");
        return creditService.decideCredit(id, request.status(), request.reason());
    }

    @PutMapping("/credits/{id}")
    public Credit updateCredit(
            @PathVariable Long id,
            @RequestBody Credit credit,
            @RequestHeader(name = "X-User-Role", required = false) String role) {
        requireAdvisorIfRoleProvided(role, "Accès refusé : seul un conseiller peut modifier une demande.");
        return creditService.updateCredit(id, credit);
    }

    private boolean isClient(String role) {
        return role != null && "CLIENT".equalsIgnoreCase(role.trim());
    }

    private void requireAdvisorIfRoleProvided(String role, String message) {
        if (role != null && !role.isBlank() && !"CONSEILLER".equalsIgnoreCase(role.trim()) && !"ADVISOR".equalsIgnoreCase(role.trim())) {
            throw new ForbiddenAccessException(message);
        }
    }

    private void enforceClientOwnership(String role, Long callerCustomerId, Long resourceCustomerId) {
        if (isClient(role)) {
            if (callerCustomerId == null || !callerCustomerId.equals(resourceCustomerId)) {
                throw new ForbiddenAccessException("Accès refusé : vous ne pouvez consulter que vos propres demandes de crédit.");
            }
        }
    }

    @ExceptionHandler(ForbiddenAccessException.class)
    @ResponseStatus(HttpStatus.FORBIDDEN)
    public Map<String, String> handleForbidden(ForbiddenAccessException e) {
        return Map.of("error", e.getMessage());
    }

    @ExceptionHandler(NoSuchElementException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public Map<String, String> handleNotFound(NoSuchElementException e) {
        return Map.of("error", e.getMessage());
    }

    @ExceptionHandler(ObjectOptimisticLockingFailureException.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    public Map<String, String> handleConcurrentDecision() {
        return Map.of("error", "Cette demande vient d'être traitée par un autre conseiller.");
    }

    @ExceptionHandler(IllegalStateException.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    public Map<String, String> handleConflict(IllegalStateException e) {
        return Map.of("error", e.getMessage());
    }

    @ExceptionHandler(IllegalArgumentException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public Map<String, String> handleBadRequest(IllegalArgumentException e) {
        return Map.of("error", e.getMessage());
    }
}
