package org.mundiapolis.ebankbot.telegram;

import org.springframework.ai.chat.model.ToolContext;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.ai.tool.definition.ToolDefinition;
import org.springframework.ai.tool.metadata.ToolMetadata;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.function.LongFunction;
import java.util.function.Supplier;

/**
 * Limite les outils des autres microservices quand la question vient d'un client, sur Telegram ou sur /chat :
 * il n'atteint que ses propres comptes, quoi que demande le LLM. Un conseiller garde tous les outils.
 */
public class ClientScopedToolCallback implements ToolCallback {

    private static final ThreadLocal<Long> WEB_CUSTOMER = new ThreadLocal<>();

    private final ToolCallback delegate;
    private final Function<String, Optional<Long>> linkedCustomer;
    private final LongFunction<String> accountsOf;
    private final ObjectMapper objectMapper;

    public ClientScopedToolCallback(ToolCallback delegate, Function<String, Optional<Long>> linkedCustomer,
                                      LongFunction<String> accountsOf, ObjectMapper objectMapper) {
        this.delegate = delegate;
        this.linkedCustomer = linkedCustomer;
        this.accountsOf = accountsOf;
        this.objectMapper = objectMapper;
    }

    @Override
    public ToolDefinition getToolDefinition() {
        return delegate.getToolDefinition();
    }

    @Override
    public ToolMetadata getToolMetadata() {
        return delegate.getToolMetadata();
    }

    @Override
    public String call(String toolInput) {
        return call(toolInput, null);
    }

    @Override
    public String call(String toolInput, ToolContext toolContext) {
        TelegramTurnContext.TurnState turn = TelegramTurnContext.get();
        Long webCustomer = WEB_CUSTOMER.get();
        if (turn == null && webCustomer == null) {
            return delegate.call(toolInput, toolContext); // conseiller sur /chat
        }
        String name = delegate.getToolDefinition().name();
        boolean accounts = name.endsWith("getAccountsByCustomerId");
        String idParameter = name.endsWith("getAccountOperations") ? "accountId" : name.endsWith("getBankAccountById") ? "id" : null;
        if (!accounts && idParameter == null) {
            return error("Cette information n'est pas accessible aux clients.");
        }
        Optional<Long> customer = turn != null ? linkedCustomer.apply(turn.chatId()) : Optional.of(webCustomer);
        if (customer.isEmpty()) {
            return error("Compte Telegram non associé. Le client doit générer un code dans l'application Angular puis envoyer /link <CODE>.");
        }
        if (accounts) {
            return delegate.call(objectMapper.writeValueAsString(Map.of("customerId", customer.get())), toolContext);
        }
        JsonNode input = objectMapper.readTree(toolInput == null || toolInput.isBlank() ? "{}" : toolInput);
        String accountId = input.path(idParameter).asString("");
        // L'identifiant complet (UUID) doit figurer parmi les comptes du client
        if (!accountId.matches("[0-9a-fA-F-]{36}") || !accountsOf.apply(customer.get()).contains(accountId)) {
            return error("Ce compte n'appartient pas au client.");
        }
        return delegate.call(objectMapper.writeValueAsString(Map.of(idParameter, accountId)), toolContext);
    }

    /** Execute une conversation web au nom d'un client identifie par son JWT. */
    public static <T> T asCustomer(long customerId, Supplier<T> conversation) {
        WEB_CUSTOMER.set(customerId);
        try {
            return conversation.get();
        } finally {
            WEB_CUSTOMER.remove();
        }
    }

    private String error(String message) {
        return objectMapper.writeValueAsString(Map.of("error", message));
    }
}
