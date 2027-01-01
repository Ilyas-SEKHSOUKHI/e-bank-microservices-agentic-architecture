package org.mundiapolis.relevesservice.controllers;

import org.mundiapolis.relevesservice.dto.BatchGenerationResponse;
import org.mundiapolis.relevesservice.entities.MonthlyStatement;
import org.mundiapolis.relevesservice.exception.ForbiddenAccessException;
import org.mundiapolis.relevesservice.repository.MonthlyStatementRepository;
import org.mundiapolis.relevesservice.service.StatementJobService;
import org.mundiapolis.relevesservice.service.StatementPdfExporter;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;

@RestController
@RequestMapping("/statements")
public class StatementRestController {

    private final StatementJobService statementJobService;
    private final MonthlyStatementRepository statementRepository;
    private final StatementPdfExporter exporter;

    public StatementRestController(StatementJobService statementJobService,
                                   MonthlyStatementRepository statementRepository,
                                   StatementPdfExporter exporter) {
        this.statementJobService = statementJobService;
        this.statementRepository = statementRepository;
        this.exporter = exporter;
    }

    @PostMapping("/generate")
    public BatchGenerationResponse generateMonthlyStatements(
            @RequestParam(name = "month", required = false) String month,
            @RequestHeader(name = "X-User-Role", required = false) String role) {
        requireAdvisorIfRoleProvided(role, "Seul un conseiller peut lancer la génération mensuelle des relevés.");
        return statementJobService.runMonthlyJob(month);
    }

    @GetMapping
    public List<MonthlyStatement> getAllStatements(
            @RequestParam(name = "month", required = false) String month,
            @RequestHeader(name = "X-User-Role", required = false) String role) {
        requireAdvisorIfRoleProvided(role, "Accès refusé : un client ne peut consulter que ses propres relevés.");
        if (month != null && !month.isBlank()) {
            return statementRepository.findByStatementMonthOrderByCustomerIdAscAccountIdAsc(month.trim());
        }
        return statementRepository.findAllByOrderByStatementMonthDescGeneratedAtDesc();
    }

    @GetMapping("/customer/{customerId}")
    public List<MonthlyStatement> getCustomerStatements(
            @PathVariable Long customerId,
            @RequestParam(name = "month", required = false) String month,
            @RequestHeader(name = "X-User-Role", required = false) String role,
            @RequestHeader(name = "X-Customer-Id", required = false) Long callerCustomerId) {
        enforceClientOwnership(role, callerCustomerId, customerId);
        if (month != null && !month.isBlank()) {
            return statementRepository.findByCustomerIdAndStatementMonthOrderByGeneratedAtDesc(customerId, month.trim());
        }
        return statementRepository.findByCustomerIdOrderByStatementMonthDescGeneratedAtDesc(customerId);
    }

    @GetMapping("/{id}")
    public MonthlyStatement getStatementById(
            @PathVariable Long id,
            @RequestHeader(name = "X-User-Role", required = false) String role,
            @RequestHeader(name = "X-Customer-Id", required = false) Long callerCustomerId) {
        MonthlyStatement statement = statementRepository.findById(id)
                .orElseThrow(() -> new NoSuchElementException("Relevé mensuel introuvable (id=" + id + ")"));
        enforceClientOwnership(role, callerCustomerId, statement.getCustomerId());
        return statement;
    }

    @GetMapping("/{id}/download")
    public ResponseEntity<byte[]> downloadStatement(
            @PathVariable Long id,
            @RequestParam(name = "format", defaultValue = "pdf") String format,
            @RequestHeader(name = "X-User-Role", required = false) String role,
            @RequestHeader(name = "X-Customer-Id", required = false) Long callerCustomerId) {
        MonthlyStatement statement = getStatementById(id, role, callerCustomerId);
        String shortAcc = statement.getAccountId().length() > 8
                ? statement.getAccountId().substring(0, 8)
                : statement.getAccountId();

        if ("csv".equalsIgnoreCase(format)) {
            byte[] csvBytes = exporter.exportCsv(statement);
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.parseMediaType("text/csv; charset=UTF-8"));
            headers.setContentDisposition(ContentDisposition.attachment()
                    .filename("releve-" + statement.getStatementMonth() + "-" + shortAcc + ".csv")
                    .build());
            return ResponseEntity.ok().headers(headers).body(csvBytes);
        }

        byte[] pdfBytes = exporter.exportPdf(statement);
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_PDF);
        headers.setContentDisposition(ContentDisposition.attachment()
                .filename("releve-" + statement.getStatementMonth() + "-" + shortAcc + ".pdf")
                .build());
        return ResponseEntity.ok().headers(headers).body(pdfBytes);
    }

    private void requireAdvisorIfRoleProvided(String role, String message) {
        if (role != null && !role.isBlank()
                && !"CONSEILLER".equalsIgnoreCase(role.trim())
                && !"ADVISOR".equalsIgnoreCase(role.trim())) {
            throw new ForbiddenAccessException(message);
        }
    }

    private void enforceClientOwnership(String role, Long callerCustomerId, Long resourceCustomerId) {
        if (role != null && "CLIENT".equalsIgnoreCase(role.trim())) {
            if (callerCustomerId == null || !callerCustomerId.equals(resourceCustomerId)) {
                throw new ForbiddenAccessException("Accès refusé : vous ne pouvez consulter ou télécharger que vos propres relevés.");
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

    @ExceptionHandler(IllegalArgumentException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public Map<String, String> handleBadRequest(IllegalArgumentException e) {
        return Map.of("error", e.getMessage());
    }
}
