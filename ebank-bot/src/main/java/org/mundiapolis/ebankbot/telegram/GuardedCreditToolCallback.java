package org.mundiapolis.ebankbot.telegram;

import org.mundiapolis.ebankbot.telegram.TelegramConfirmationService.CreditDraft;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.model.ToolContext;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.ai.tool.definition.ToolDefinition;
import org.springframework.ai.tool.metadata.ToolMetadata;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.node.ObjectNode;

import java.util.UUID;

/**
 * Décorateur de sécurité autour des outils MCP de credit-service :
 * 1) Injecte toujours le telegramChatId vérifié par Telegram (anti-usurpation).
 * 2) Bloque l'appel submitTelegramCreditRequest tant que le client n'a pas confirmé explicitement.
 */
public class GuardedCreditToolCallback implements ToolCallback {
    private static final Logger log = LoggerFactory.getLogger(GuardedCreditToolCallback.class);

    private final ToolCallback delegate;
    private final TelegramConfirmationService confirmationService;
    private final ObjectMapper objectMapper;

    public GuardedCreditToolCallback(ToolCallback delegate,
                                     TelegramConfirmationService confirmationService,
                                     ObjectMapper objectMapper) {
        this.delegate = delegate;
        this.confirmationService = confirmationService;
        this.objectMapper = objectMapper;
    }

    public static boolean requiresGuard(ToolCallback callback) {
        if (callback == null || callback.getToolDefinition() == null) {
            return false;
        }
        String name = callback.getToolDefinition().name();
        return name.endsWith("submitTelegramCreditRequest")
                || name.endsWith("linkTelegramAccount")
                || name.endsWith("getMyCreditRequests")
                || name.endsWith("getMyCreditRequestByReference");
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
        String toolName = delegate.getToolDefinition().name();
        TelegramTurnContext.TurnState turn = TelegramTurnContext.get();

        if (turn == null || turn.chatId() == null || turn.chatId().isBlank()) {
            return "{\"error\":\"Cet outil MCP est réservé à une conversation Telegram vérifiée. Utilisez l'application Angular depuis le navigateur.\"}";
        }

        if (toolName.endsWith("submitTelegramCreditRequest") && !turn.confirmationGranted()) {
            log.info("Blocked unconfirmed submitTelegramCreditRequest for chatId={}; requesting explicit confirmation.", turn.chatId());
            CreditDraft draft = readDraft(toolInput);
            if (draft == null) {
                return "{\"error\":\"Montant positif et durée en mois (nombre entier) requis. Demande au client la valeur manquante.\"}";
            }
            confirmationService.awaitConfirmation(turn.chatId(), draft);
            return "{\"status\":\"CONFIRMATION_REQUIRED\",\"message\":\"Aucune demande de crédit n'a encore été créée. Affiche un récapitulatif clair (montant, durée en mois, type) et demande au client de répondre explicitement CONFIRMER ou OUI pour enregistrer sa demande, ou ANNULER pour abandonner.\"}";
        }

        String sanitizedInput = enforceVerifiedTelegramIdentity(toolName, toolInput, turn);
        String result = toolContext != null
                ? delegate.call(sanitizedInput, toolContext)
                : delegate.call(sanitizedInput);

        if (toolName.endsWith("submitTelegramCreditRequest")) {
            turn.creditSubmitted().set(true);
            confirmationService.clear(turn.chatId());
        }
        return result;
    }

    private CreditDraft readDraft(String toolInput) {
        try {
            JsonNode input = objectMapper.readTree(toolInput);
            double amount = input.path("amount").asDouble(0);
            double duration = input.path("durationMonths").asDouble(0);
            if (amount <= 0 || duration < 1 || duration > 360 || duration != Math.rint(duration)) {
                return null;
            }
            return new CreditDraft(UUID.randomUUID().toString(), amount, (int) duration, input.path("creditType").asString(""));
        } catch (RuntimeException e) {
            return null;
        }
    }

    private String enforceVerifiedTelegramIdentity(String toolName, String rawInput, TelegramTurnContext.TurnState turn) {
        try {
            JsonNode node = (rawInput == null || rawInput.isBlank())
                    ? objectMapper.createObjectNode()
                    : objectMapper.readTree(rawInput);
            ObjectNode obj = node instanceof ObjectNode objectNode
                    ? objectNode
                    : objectMapper.createObjectNode();

            obj.put("telegramChatId", turn.chatId());
            if (toolName.endsWith("linkTelegramAccount") && turn.username() != null && !turn.username().isBlank()) {
                obj.put("telegramUsername", turn.username());
            }
            return objectMapper.writeValueAsString(obj);
        } catch (Exception e) {
            // Ne jamais transmettre une identite non verifiee : l'appel est abandonne
            throw new IllegalArgumentException("Arguments invalides pour l'outil " + toolName, e);
        }
    }
}
