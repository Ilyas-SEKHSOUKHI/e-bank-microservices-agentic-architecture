package org.mundiapolis.ebankbot.telegram;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.mundiapolis.ebankbot.telegram.TelegramConfirmationService.CreditDraft;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.ai.tool.definition.DefaultToolDefinition;
import org.springframework.ai.tool.definition.ToolDefinition;
import tools.jackson.databind.ObjectMapper;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class TelegramScopeAndDraftTest {

    private static final String OWN = "11111111-1111-1111-1111-111111111111";
    private static final String OTHER = "22222222-2222-2222-2222-222222222222";

    private final ObjectMapper json = new ObjectMapper();
    private final TelegramConfirmationService confirmations = new TelegramConfirmationService();
    private final List<String> calls = new ArrayList<>();

    @AfterEach
    void cleanup() {
        TelegramTurnContext.clear();
    }

    private ToolCallback tool(String name) {
        return new ToolCallback() {
            @Override
            public ToolDefinition getToolDefinition() {
                return DefaultToolDefinition.builder().name(name).description(name).inputSchema("{}").build();
            }

            @Override
            public String call(String input) {
                calls.add(input);
                return "ok";
            }
        };
    }

    private ToolCallback scoped(String name, Long linkedCustomer) {
        return new ClientScopedToolCallback(tool(name), chat -> Optional.ofNullable(linkedCustomer),
                customer -> "[{\"id\":\"" + OWN + "\"}]", json);
    }

    @Test
    void telegramClientReachesOnlyTheirOwnAccounts() {
        TelegramTurnContext.set("42", "x", false);
        assertTrue(scoped("getAllCustomers", 1L).call("{}").contains("error"));
        assertTrue(scoped("saveCustomer", 1L).call("{}").contains("error"));
        assertTrue(scoped("getAllBankAccounts", 1L).call("{}").contains("error"));
        assertTrue(scoped("getAccountOperations", 1L).call("{\"accountId\":\"" + OTHER + "\"}").contains("error"));
        assertTrue(scoped("getAccountsByCustomerId", null).call("{\"customerId\":1}").contains("error"));
        assertTrue(calls.isEmpty());

        scoped("getAccountsByCustomerId", 1L).call("{\"customerId\":2}");
        assertEquals("{\"customerId\":1}", calls.get(0));
        assertEquals("ok", scoped("getAccountOperations", 1L).call("{\"accountId\":\"" + OWN + "\"}"));
    }

    @Test
    void webClientIsLimitedToTheCustomerOfTheirToken() {
        ClientScopedToolCallback.asCustomer(3L, () -> {
            assertTrue(scoped("getAllCustomers", null).call("{}").contains("error"));
            return scoped("getAccountsByCustomerId", null).call("{\"customerId\":1}");
        });
        assertEquals(List.of("{\"customerId\":3}"), calls);
    }

    @Test
    void advisorChatKeepsEveryTool() {
        assertEquals("ok", scoped("getAllCustomers", null).call("{}"));
    }

    @Test
    void confirmationAppliesToTheRecapitulatedValuesAndOnlyOnce() {
        TelegramTurnContext.set("42", "x", false);
        var guard = new GuardedCreditToolCallback(tool("submitTelegramCreditRequest"), confirmations, json);
        guard.call("{\"amount\":20000,\"durationMonths\":24}");
        assertTrue(calls.isEmpty());

        CreditDraft draft = confirmations.takeConfirmedDraft("42", "Oui").orElseThrow();
        assertEquals(20000, draft.amount());
        assertEquals(24, draft.durationMonths());
        assertTrue(TelegramBot.recap(draft).contains("20000 MAD"));
        assertTrue(confirmations.takeConfirmedDraft("42", "Oui").isEmpty());
    }

    @Test
    void changingTheSubjectOrMissingValuesLeaveNothingToConfirm() {
        TelegramTurnContext.set("42", "x", false);
        var guard = new GuardedCreditToolCallback(tool("submitTelegramCreditRequest"), confirmations, json);
        assertTrue(guard.call("{\"amount\":20000}").contains("error"));
        assertTrue(confirmations.pendingDraft("42").isEmpty());

        guard.call("{\"amount\":20000,\"durationMonths\":24}");
        confirmations.evaluateTurnConfirmation("42", "Quels sont mes comptes ?");
        assertTrue(confirmations.takeConfirmedDraft("42", "oui").isEmpty());
        assertTrue(calls.isEmpty());
    }

    @Test
    void businessRefusalIsDistinguishedFromAnOutage() {
        assertEquals("Identifiant client invalide.", TelegramBot.refusalMessage(new RuntimeException("x", new IllegalStateException(
                "Error calling tool: [TextContent[annotations=null, text=Identifiant client invalide., meta=null]]"))));
        assertNull(TelegramBot.refusalMessage(new RuntimeException("Connection refused")));
    }

    @Test
    void lostMcpSessionIsRetriedOnceExceptForNonIdempotentCreations() {
        assertEquals("ok", new ReconnectingToolCallback(failingOnce("getMyCreditRequests")).call("{}"));
        assertThrows(RuntimeException.class, () -> new ReconnectingToolCallback(failingOnce("saveCustomer")).call("{}"));
    }

    private ToolCallback failingOnce(String name) {
        ToolCallback tool = tool(name);
        return new ToolCallback() {
            private boolean failed;

            @Override
            public ToolDefinition getToolDefinition() {
                return tool.getToolDefinition();
            }

            @Override
            public String call(String input) {
                if (!failed) {
                    failed = true;
                    throw new RuntimeException(new RuntimeException("MCP session with server terminated"));
                }
                return tool.call(input);
            }
        };
    }
}
