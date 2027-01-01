package org.mundiapolis.ebankbot.telegram;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.Optional;
import java.util.function.Supplier;

/** Client E-Bank associe a une conversation Telegram, d'apres credit-service. */
@Component
public class LinkedCustomers {

    private record Link(boolean linked, Long customerId) {
    }

    private final RestClient http;
    private final Supplier<String> botAuthorization;

    public LinkedCustomers(@Value("${spring.ai.mcp.client.streamable-http.connections.credit.url}") String creditServiceUrl,
                           Supplier<String> botAuthorization) {
        this.http = RestClient.create(creditServiceUrl);
        this.botAuthorization = botAuthorization;
    }

    public Optional<Long> find(String chatId) {
        Link link = http.get().uri("/telegram-links/chat/{chatId}", chatId)
                .header("Authorization", botAuthorization.get())
                .retrieve().body(Link.class);
        return link != null && link.linked() ? Optional.ofNullable(link.customerId()) : Optional.empty();
    }
}
