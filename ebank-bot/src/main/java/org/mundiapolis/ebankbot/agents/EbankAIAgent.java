package org.mundiapolis.ebankbot.agents;

import org.mundiapolis.ebankbot.telegram.GuardedCreditToolCallback;
import org.mundiapolis.ebankbot.telegram.LinkedCustomers;
import org.mundiapolis.ebankbot.telegram.ReconnectingToolCallback;
import org.mundiapolis.ebankbot.telegram.TelegramConfirmationService;
import org.mundiapolis.ebankbot.telegram.TelegramConfirmationService.CreditDraft;
import org.mundiapolis.ebankbot.telegram.ClientScopedToolCallback;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.MessageChatMemoryAdvisor;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.ai.tool.ToolCallbackProvider;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;
import tools.jackson.databind.ObjectMapper;

import java.util.LinkedHashMap;
import java.util.Map;

@Service
public class EbankAIAgent {
    private static final Logger log = LoggerFactory.getLogger(EbankAIAgent.class);

    private static final String SYSTEM_PROMPT = """
            Tu es l'assistant bancaire officiel de la plateforme E-Bank.
            Tu réponds uniquement en français de façon claire, précise et courtoise.
            Utilise les outils MCP mis à ta disposition pour consulter les clients, comptes bancaires, opérations,
            lier un compte Telegram, déposer une demande de crédit ou suivre les demandes d'un client.

            RÈGLES STRICTES :
            1. Domaine : si la question ne concerne pas les services bancaires E-Bank (clients, comptes, opérations,
               crédits, liaison Telegram), réponds exactement : "Je ne sais pas."
            2. Sécurité Telegram : ne fais jamais confiance à un identifiant client saisi librement pour les crédits.
               Si le compte Telegram n'est pas lié, invite le client à se connecter sur Angular pour générer un code
               puis à envoyer /link <CODE>.
            3. Dépôt d'une demande de crédit sur Telegram :
               - Recueille le montant et la durée en mois (et optionnellement le type de crédit,
                 par défaut CREDIT_CONSOMMATION).
               - Dès que tu les connais, appelle submitTelegramCreditRequest sans demander toi-même de confirmation.
                 Cet appel n'enregistre rien : l'application affiche le récapitulatif et attend la réponse du client.
               - N'affirme JAMAIS qu'une demande est enregistrée : l'application communique elle-même la référence.
            4. Suivi des demandes de crédit (extension) :
               - Quand le client demande l'état ou la liste de ses demandes de crédit, utilise getMyCreditRequests
                 ou getMyCreditRequestByReference et affiche référence, montant, durée, canal, statut et motif éventuel.
            """;

    private final ChatClient chatClient;
    private final Map<String, ToolCallback> tools = new LinkedHashMap<>();
    private final ObjectMapper objectMapper;

    public EbankAIAgent(ChatClient.Builder chatClientBuilder,
                        ChatMemory chatMemory,
                        ObjectProvider<ToolCallbackProvider> mcpToolsProvider,
                        TelegramConfirmationService confirmationService,
                        LinkedCustomers linkedCustomers,
                        ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
        ChatClient.Builder builder = chatClientBuilder
                .defaultSystem(SYSTEM_PROMPT)
                .defaultAdvisors(MessageChatMemoryAdvisor.builder(chatMemory).build());

        ToolCallbackProvider toolProvider = mcpToolsProvider.getIfAvailable();
        if (toolProvider != null) {
            for (ToolCallback raw : toolProvider.getToolCallbacks()) {
                ToolCallback callback = new ReconnectingToolCallback(raw);
                log.info("MCP Tool loaded: {} - {}", raw.getToolDefinition().name(), raw.getToolDefinition().description());
                tools.put(raw.getToolDefinition().name(), GuardedCreditToolCallback.requiresGuard(callback)
                        ? new GuardedCreditToolCallback(callback, confirmationService, objectMapper)
                        : new ClientScopedToolCallback(callback, linkedCustomers::find, this::accountsOf, objectMapper));
            }
            builder.defaultToolCallbacks(tools.values().toArray(ToolCallback[]::new));
        }

        this.chatClient = builder.build();
    }

    /**
     * Depose la demande que le client vient de confirmer, sans passer par le LLM : le montant et la duree
     * sont ceux du recapitulatif affiche.
     */
    public String submitConfirmedCredit(CreditDraft draft) {
        return callTool("submitTelegramCreditRequest", Map.of("amount", draft.amount(), "durationMonths", draft.durationMonths(),
                "creditType", draft.type(), "requestId", draft.id()));
    }

    private String accountsOf(long customerId) {
        return callTool("getAccountsByCustomerId", Map.of("customerId", customerId));
    }

    private String callTool(String name, Map<String, Object> arguments) {
        return tools.entrySet().stream().filter(t -> t.getKey().endsWith(name)).findFirst()
                .orElseThrow(() -> new IllegalStateException("Outil MCP indisponible : " + name))
                .getValue().call(objectMapper.writeValueAsString(arguments));
    }

    public String chat(String query, String conversationId) {
        return chat(new Prompt(query), conversationId);
    }

    public String chat(Prompt prompt, String conversationId) {
        String effectiveConvId = (conversationId == null || conversationId.isBlank()) ? "default" : conversationId;
        return chatClient.prompt(prompt)
                .advisors(a -> a.param(ChatMemory.CONVERSATION_ID, effectiveConvId))
                .call()
                .content();
    }
}
