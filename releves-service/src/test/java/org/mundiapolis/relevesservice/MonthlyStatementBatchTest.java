package org.mundiapolis.relevesservice;

import org.junit.jupiter.api.Test;
import org.mundiapolis.relevesservice.controllers.StatementRestController;
import org.mundiapolis.relevesservice.dto.AccountMonthlyActivityDto;
import org.mundiapolis.relevesservice.dto.AccountOperationDto;
import org.mundiapolis.relevesservice.dto.BatchGenerationResponse;
import org.mundiapolis.relevesservice.entities.MonthlyStatement;
import org.mundiapolis.relevesservice.exception.ForbiddenAccessException;
import org.mundiapolis.relevesservice.feign.EbankRestClient;
import org.mundiapolis.relevesservice.repository.MonthlyStatementRepository;
import org.mundiapolis.relevesservice.service.StatementJobService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

@SpringBootTest(properties = {
        "spring.cloud.discovery.enabled=false",
        "eureka.client.enabled=false"
})
class MonthlyStatementBatchTest {

    @MockitoBean
    private EbankRestClient ebankRestClient;

    @Autowired
    private StatementJobService statementJobService;

    @Autowired
    private MonthlyStatementRepository statementRepository;

    @Autowired
    private StatementRestController statementRestController;

    @Test
    void shouldGenerateStatementsComputeExactBalancesAvoidDuplicatesAndEnforceRbac() {
        String month = "2026-11";

        AccountMonthlyActivityDto activeAcc1 = new AccountMonthlyActivityDto(
                "ACC-TEST-1",
                1L,
                "CURRENT-ACCOUNT",
                month,
                13300.0,    // currentBalance (after a -500 debit in Dec)
                -500.0,     // netChangeAfterMonth => closing end of Nov = 13800
                List.of(
                        new AccountOperationDto(1L, "ACC-TEST-1", LocalDateTime.of(2026, 11, 5, 10, 0), 5000.0, "CREDIT", "Salaire"),
                        new AccountOperationDto(2L, "ACC-TEST-1", LocalDateTime.of(2026, 11, 12, 14, 0), 1200.0, "DEBIT", "Loyer")
                )
        );
        AccountMonthlyActivityDto activeAcc2 = new AccountMonthlyActivityDto(
                "ACC-TEST-2",
                2L,
                "SAVING-ACCOUNT",
                month,
                8500.0,
                0.0,
                List.of(
                        new AccountOperationDto(3L, "ACC-TEST-2", LocalDateTime.of(2026, 11, 8, 9, 0), 1500.0, "CREDIT", "Épargne")
                )
        );
        AccountMonthlyActivityDto inactiveAcc = new AccountMonthlyActivityDto(
                "ACC-INACTIVE",
                3L,
                "CURRENT-ACCOUNT",
                month,
                4000.0,
                0.0,
                List.of()
        );

        when(ebankRestClient.getMonthlyActivities(month))
                .thenReturn(List.of(activeAcc1, activeAcc2, inactiveAcc));

        // 1ère exécution : 2 relevés créés (le compte inactif est ignoré)
        BatchGenerationResponse run1 = statementJobService.runMonthlyJob(month);
        assertEquals("COMPLETED", run1.jobStatus());
        assertEquals(2L, run1.createdCount());
        assertEquals(0L, run1.skippedDuplicatesCount());
        assertEquals(2L, run1.totalStatementsForMonth());

        MonthlyStatement stmt1 = statementRepository.findByAccountIdAndStatementMonth("ACC-TEST-1", month).orElseThrow();
        assertEquals(5000.0, stmt1.getTotalCredits());
        assertEquals(1200.0, stmt1.getTotalDebits());
        assertEquals(13800.0, stmt1.getClosingBalance());
        assertEquals(10000.0, stmt1.getOpeningBalance());
        assertEquals(2, stmt1.getOperations().size());
        assertTrue(statementRepository.findByAccountIdAndStatementMonth("ACC-INACTIVE", month).isEmpty());

        // 2ème exécution sur le MÊME mois : 0 doublon créé !
        BatchGenerationResponse run2 = statementJobService.runMonthlyJob(month);
        assertEquals("COMPLETED", run2.jobStatus());
        assertEquals(0L, run2.createdCount());
        assertEquals(2L, run2.skippedDuplicatesCount());
        assertEquals(2L, run2.totalStatementsForMonth());
        assertEquals(2L, statementRepository.countByStatementMonth(month));

        // Export PDF réel + RBAC client
        ResponseEntity<byte[]> pdfResp = statementRestController.downloadStatement(stmt1.getId(), "pdf", "CLIENT", 1L);
        assertEquals(200, pdfResp.getStatusCode().value());
        assertNotNull(pdfResp.getBody());
        assertTrue(new String(pdfResp.getBody(), 0, 5, StandardCharsets.ISO_8859_1).startsWith("%PDF-"));

        // Un autre client (ID 2) ne peut PAS consulter/télécharger le relevé du client 1
        assertThrows(ForbiddenAccessException.class, () ->
                statementRestController.getStatementById(stmt1.getId(), "CLIENT", 2L));
        assertThrows(ForbiddenAccessException.class, () ->
                statementRestController.downloadStatement(stmt1.getId(), "pdf", "CLIENT", 2L));
        // Un client ne peut PAS déclencher le job batch
        assertThrows(ForbiddenAccessException.class, () ->
                statementRestController.generateMonthlyStatements(month, "CLIENT"));
    }
}
