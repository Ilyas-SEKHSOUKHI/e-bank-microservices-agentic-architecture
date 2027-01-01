package org.mundiapolis.ebankbot.telegram;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.ai.tool.definition.DefaultToolDefinition;
import org.springframework.ai.tool.definition.ToolDefinition;
import tools.jackson.databind.ObjectMapper;

import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

class TelegramBotAndGuardTest {

    private final ObjectMapper objectMapper = new ObjectMapper();

    @AfterEach
    void cleanup() {
        TelegramTurnContext.clear();
    }

    @Test
    void splitMessageShouldHandleEmptyShortAndLongText() {
        assertEquals(List.of("Je ne sais pas."), TelegramBot.splitMessage("  "));
        assertEquals(List.of("Bonjour"), TelegramBot.splitMessage("Bonjour"));

        String longText = ("Ligne bancaire de test 0123456789\n").repeat(200);
        List<String> chunks = TelegramBot.splitMessage(longText);
        assertTrue(chunks.size() > 1);
        assertTrue(chunks.stream().allMatch(c -> c.length() <= 4000));
    }

    @Test
    void guardShouldBlockCreditSubmissionBeforeExplicitConfirmationAndAllowAfter() {
        TelegramConfirmationService confirmationService = new TelegramConfirmationService();
        AtomicInteger delegateCalls = new AtomicInteger(0);
        AtomicReference<String> receivedPayload = new AtomicReference<>();

        ToolCallback fakeSubmitTool = new ToolCallback() {
            @Override
            public ToolDefinition getToolDefinition() {
                return DefaultToolDefinition.builder()
                        .name("credit_submitTelegramCreditRequest")
                        .description("Submit credit")
                        .inputSchema("{}")
                        .build();
            }

            @Override
            public String call(String toolInput) {
                delegateCalls.incrementAndGet();
                receivedPayload.set(toolInput);
                return "{\"reference\":\"CRD-2027-TEST0001\",\"status\":\"EN_ATTENTE\"}";
            }
        };

        GuardedCreditToolCallback guarded = new GuardedCreditToolCallback(fakeSubmitTool, confirmationService, objectMapper);

        // Tour 1 : sans confirmation explicite -> BLOQUÉ (0 appel vers credit-service)
        boolean confirmedTurn1 = confirmationService.evaluateTurnConfirmation("12345", "Je veux un crédit de 20000 sur 24 mois");
        assertFalse(confirmedTurn1);
        TelegramTurnContext.set("12345", "younes", confirmedTurn1);
        String resp1 = guarded.call("{\"telegramChatId\":\"SPOOFED\",\"amount\":20000,\"durationMonths\":24}");
        assertTrue(resp1.contains("CONFIRMATION_REQUIRED"));
        assertEquals(0, delegateCalls.get());
        assertTrue(confirmationService.isAwaitingConfirmation("12345"));
        TelegramTurnContext.clear();

        // Interruption / changement de sujet -> annule l'attente, 0 appel créé
        boolean confirmedInterrupted = confirmationService.evaluateTurnConfirmation("12345", "Finalement montre moi mes comptes");
        assertFalse(confirmedInterrupted);
        assertFalse(confirmationService.isAwaitingConfirmation("12345"));
        assertEquals(0, delegateCalls.get());

        // Nouveau récapitulatif suivi d'une confirmation explicite "OUI"
        confirmationService.markAwaitingConfirmation("12345");
        boolean confirmedTurn2 = confirmationService.evaluateTurnConfirmation("12345", "Oui, je confirme !");
        assertTrue(confirmedTurn2);
        TelegramTurnContext.set("12345", "younes", confirmedTurn2);
        String resp2 = guarded.call("{\"telegramChatId\":\"SPOOFED_999\",\"amount\":20000,\"durationMonths\":24}");
        assertTrue(resp2.contains("CRD-2027-TEST0001"));
        assertEquals(1, delegateCalls.get());
        // Vérifier que le chatId usurpé a été remplacé par le vrai chatId vérifié
        assertTrue(receivedPayload.get().contains("\"telegramChatId\":\"12345\""));
        assertFalse(receivedPayload.get().contains("SPOOFED_999"));
        assertFalse(confirmationService.isAwaitingConfirmation("12345"));
    }

    @Test
    void guardShouldEnforceVerifiedChatIdOnTrackingTool() {
        TelegramConfirmationService confirmationService = new TelegramConfirmationService();
        AtomicReference<String> captured = new AtomicReference<>();

        ToolCallback fakeTrackTool = new ToolCallback() {
            @Override
            public ToolDefinition getToolDefinition() {
                return DefaultToolDefinition.builder()
                        .name("credit_getMyCreditRequests")
                        .description("Track credits")
                        .inputSchema("{}")
                        .build();
            }

            @Override
            public String call(String toolInput) {
                captured.set(toolInput);
                return "[]";
            }
        };

        GuardedCreditToolCallback guarded = new GuardedCreditToolCallback(fakeTrackTool, confirmationService, objectMapper);
        TelegramTurnContext.set("77777", "client1", false);
        guarded.call("{\"telegramChatId\":\"88888\"}");
        assertTrue(captured.get().contains("\"telegramChatId\":\"77777\""));
        assertFalse(captured.get().contains("88888"));
    }
}
