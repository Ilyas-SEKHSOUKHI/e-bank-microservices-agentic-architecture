package org.mundiapolis.ebankbot.security;

import io.modelcontextprotocol.client.transport.customizer.McpSyncHttpClientRequestCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.oauth2.client.AuthorizedClientServiceOAuth2AuthorizedClientManager;
import org.springframework.security.oauth2.client.OAuth2AuthorizeRequest;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClientService;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;

import java.util.function.Supplier;

/** Jeton Keycloak du compte de service du chatbot (role BOT), joint a chaque appel vers les microservices. */
@Configuration
public class BotToken {

    @Bean
    Supplier<String> botAuthorization(ClientRegistrationRepository registrations, OAuth2AuthorizedClientService clients) {
        // Variante sans requete HTTP entrante : les messages Telegram arrivent dans un thread dedie
        var manager = new AuthorizedClientServiceOAuth2AuthorizedClientManager(registrations, clients);
        var request = OAuth2AuthorizeRequest.withClientRegistrationId("ebank-bot").principal("ebank-bot").build();
        return () -> {
            var client = manager.authorize(request);
            if (client == null) {
                throw new IllegalStateException("Aucun jeton obtenu aupres de Keycloak");
            }
            return "Bearer " + client.getAccessToken().getTokenValue();
        };
    }

    @Bean
    McpSyncHttpClientRequestCustomizer mcpBearerToken(Supplier<String> botAuthorization) {
        return (builder, method, endpoint, body, context) -> builder.header("Authorization", botAuthorization.get());
    }
}
