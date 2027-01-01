package org.mundiapolis.ebankbot.controllers;

import org.mundiapolis.ebankbot.agents.EbankAIAgent;
import org.mundiapolis.ebankbot.telegram.ClientScopedToolCallback;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class EbankChatbotController {

    private final EbankAIAgent agent;

    public EbankChatbotController(EbankAIAgent agent) {
        this.agent = agent;
    }

    @GetMapping(value = "/chat", produces = "text/plain;charset=UTF-8")
    @PreAuthorize("hasAnyRole('CLIENT', 'CONSEILLER')")
    public String chat(
            @RequestParam(name = "query", defaultValue = "Bonjour") String query,
            @RequestParam(name = "conversationId", defaultValue = "default") String conversationId,
            JwtAuthenticationToken user) {

        // Memoire propre a chaque utilisateur, distincte des conversations Telegram ("tg-...")
        String memoryId = "web-" + user.getName() + "-" + conversationId;
        boolean advisor = user.getAuthorities().stream().anyMatch(r -> "ROLE_CONSEILLER".equals(r.getAuthority()));
        if (advisor) {
            return agent.chat(query, memoryId);
        }
        if (!(user.getToken().getClaim("customer_id") instanceof Number customerId)) {
            throw new AccessDeniedException("Ce compte n'est rattache a aucun client");
        }
        return ClientScopedToolCallback.asCustomer(customerId.longValue(), () -> agent.chat(query, memoryId));
    }
}
