package ma.mundiapolis.creditservice;

import ma.mundiapolis.creditservice.controllers.CreditRestController;
import ma.mundiapolis.creditservice.dto.CreditStatsResponse;
import ma.mundiapolis.creditservice.dto.DecisionRequest;
import ma.mundiapolis.creditservice.entities.Credit;
import ma.mundiapolis.creditservice.entities.CreditChannel;
import ma.mundiapolis.creditservice.entities.CreditStatus;
import ma.mundiapolis.creditservice.entities.TelegramAccountLink;
import ma.mundiapolis.creditservice.exception.ForbiddenAccessException;
import ma.mundiapolis.creditservice.mcp.CreditMcpTools;
import ma.mundiapolis.creditservice.service.CreditService;
import ma.mundiapolis.creditservice.service.TelegramLinkService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(properties = {
        "spring.cloud.discovery.enabled=false",
        "eureka.client.enabled=false"
})
class CreditServiceBusinessTest {

    @Autowired
    private CreditService creditService;

    @Autowired
    private TelegramLinkService telegramLinkService;

    @Autowired
    private CreditMcpTools creditMcpTools;

    @Autowired
    private CreditRestController creditRestController;

    @Test
    void shouldSubmitCreditAcceptRefuseAndEnforceImmutability() {
        Credit created = creditService.submitCreditRequest(1L, 30000.0, 24, "CREDIT_AUTO", CreditChannel.ANGULAR);
        assertNotNull(created.getId());
        assertNotNull(created.getReference());
        assertTrue(created.getReference().startsWith("CRD-"));
        assertEquals(CreditStatus.EN_ATTENTE.name(), created.getStatus());
        assertEquals(CreditChannel.ANGULAR, created.getChannel());

        // Refusal without motif must fail
        assertThrows(IllegalArgumentException.class, () ->
                creditService.decideCredit(created.getId(), "REFUSEE", "   "));

        // Accept succeeds
        Credit decided = creditService.decideCredit(created.getId(), "ACCEPTEE", "Revenus stables");
        assertEquals(CreditStatus.ACCEPTEE.name(), decided.getStatus());
        assertEquals("Revenus stables", decided.getDecisionReason());
        assertNotNull(decided.getDecidedAt());

        // Immutability: deciding again must fail
        assertThrows(IllegalStateException.class, () ->
                creditService.decideCredit(created.getId(), "REFUSEE", "Changement d'avis"));
    }

    @Test
    void shouldLinkTelegramSubmitAndTrackOnlyOwnCreditRequestsViaMcp() {
        TelegramAccountLink pending1 = telegramLinkService.generateLinkCode(1L, "Ilyas");
        assertNotNull(pending1.getLinkCode());
        assertFalse(pending1.isLinked());

        var linkResp = creditMcpTools.linkTelegramAccount(pending1.getLinkCode(), "chat-client-1", "ilyas_tg");
        assertEquals(true, linkResp.get("linked"));
        assertEquals(1L, linkResp.get("customerId"));

        // Submit credit via Telegram MCP
        Credit tgCredit = creditMcpTools.submitTelegramCreditRequest("chat-client-1", 15000.0, 12, "CREDIT_CONSOMMATION");
        assertEquals(CreditChannel.TELEGRAM, tgCredit.getChannel());
        assertEquals(1L, tgCredit.getCustomerId());
        assertEquals(CreditStatus.EN_ATTENTE.name(), tgCredit.getStatus());

        // Track own credits via MCP
        List<Credit> myCredits = creditMcpTools.getMyCreditRequests("chat-client-1");
        assertTrue(myCredits.stream().anyMatch(c -> c.getReference().equals(tgCredit.getReference())));

        Credit tracked = creditMcpTools.getMyCreditRequestByReference("chat-client-1", tgCredit.getReference());
        assertEquals(tgCredit.getReference(), tracked.getReference());

        // Link another Telegram chat for customer 2 and verify they CANNOT see customer 1's request
        TelegramAccountLink pending2 = telegramLinkService.generateLinkCode(2L, "Mohamed");
        creditMcpTools.linkTelegramAccount(pending2.getLinkCode(), "chat-client-2", "mohamed_tg");
        assertThrows(SecurityException.class, () ->
                creditMcpTools.getMyCreditRequestByReference("chat-client-2", tgCredit.getReference()));
    }

    @Test
    void shouldEnforceServerSideRbacAndComputeStats() {
        Credit client1Credit = creditService.submitCreditRequest(1L, 12000.0, 18, "CREDIT_CONSOMMATION", CreditChannel.ANGULAR);

        // Client 1 can read own credit
        assertEquals(client1Credit.getId(), creditRestController.getCreditById(client1Credit.getId(), "CLIENT", 1L).getId());

        // Client 2 CANNOT read Client 1's credit
        assertThrows(ForbiddenAccessException.class, () ->
                creditRestController.getCreditById(client1Credit.getId(), "CLIENT", 2L));
        assertThrows(ForbiddenAccessException.class, () ->
                creditRestController.getCreditsByCustomer(1L, "CLIENT", 2L));

        // Client CANNOT access advisor dashboard or take decisions
        assertThrows(ForbiddenAccessException.class, () ->
                creditRestController.getStats(null, null, "CLIENT"));
        assertThrows(ForbiddenAccessException.class, () ->
                creditRestController.decideCredit(client1Credit.getId(), new DecisionRequest("ACCEPTEE", "Auto"), "CLIENT"));

        // Advisor CAN access stats and decide
        CreditStatsResponse stats = creditRestController.getStats(LocalDate.now().minusDays(30), LocalDate.now(), "CONSEILLER");
        assertTrue(stats.totalCount() >= 3);
        assertTrue(stats.acceptedCount() >= 1);
        assertTrue(stats.refusedCount() >= 1);
        assertTrue(stats.pendingCount() >= 1);
        assertTrue(stats.averageDecisionDelayHours() > 0);
    }
}
