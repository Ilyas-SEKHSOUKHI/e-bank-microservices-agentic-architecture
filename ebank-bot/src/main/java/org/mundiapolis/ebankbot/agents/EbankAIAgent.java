package org.mundiapolis.ebankbot.agents;

import org.mundiapolis.ebankbot.telegram.GuardedCreditToolCallback;
import org.mundiapolis.ebankbot.telegram.TelegramConfirmationService;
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

import java.util.Arrays;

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
               - Recueille impérativement le montant et la durée en mois (et optionnellement le type de crédit,
                 par défaut CREDIT_CONSOMMATION).
               - Affiche TOUJOURS un récapitulatif structuré (Montant, Durée, Type) et demande explicitement au client
                 de répondre CONFIRMER (ou OUI) pour valider, ou ANNULER (ou NON) pour abandonner.
               - N'appelle JAMAIS submitTelegramCreditRequest avant que le client ait répondu positivement au récapitulatif.
               - Une fois la demande enregistrée, renvoie clairement la référence (CRD-...) et le statut EN_ATTENTE.
            4. Suivi des demandes de crédit (extension) :
               - Quand le client demande l'état ou la liste de ses demandes de crédit, utilise getMyCreditRequests
                 ou getMyCreditRequestByReference et affiche référence, montant, durée, canal, statut et motif éventuel.
            """;

    private final ChatClient chatClient;

    public EbankAIAgent(ChatClient.Builder chatClientBuilder,
                        ChatMemory chatMemory,
                        ObjectProvider<ToolCallbackProvider> mcpToolsProvider,
                        TelegramConfirmationService confirmationService,
                        ObjectMapper objectMapper) {
        ChatClient.Builder builder = chatClientBuilder
                .defaultSystem(SYSTEM_PROMPT)
                .defaultAdvisors(MessageChatMemoryAdvisor.builder(chatMemory).build());

        ToolCallbackProvider toolProvider = mcpToolsProvider.getIfAvailable();
        if (toolProvider != null) {
            ToolCallback[] rawCallbacks = toolProvider.getToolCallbacks();
            ToolCallback[] guardedCallbacks = Arrays.stream(rawCallbacks)
                    .map(cb -> {
                        log.info("MCP Tool loaded: {} - {}", cb.getToolDefinition().name(), cb.getToolDefinition().description());
                        if (GuardedCreditToolCallback.requiresGuard(cb)) {
                            return new GuardedCreditToolCallback(cb, confirmationService, objectMapper);
                        }
                        return cb;
                    })
                    .toArray(ToolCallback[]::new);
            builder.defaultToolCallbacks(guardedCallbacks);
        }

        this.chatClient = builder.build();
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
