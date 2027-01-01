package org.mundiapolis.gatewayservice;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.reactive.EnableWebFluxSecurity;
import org.springframework.security.config.web.server.ServerHttpSecurity;
import org.springframework.security.web.server.SecurityWebFilterChain;

/**
 * La Gateway verifie le JWT Keycloak puis le relaie tel quel. Les droits fins (CLIENT / CONSEILLER)
 * sont appliques par chaque microservice, qui reste protege meme si on le joint directement.
 */
@Configuration
@EnableWebFluxSecurity
public class SecurityConfig {

    @Bean
    SecurityWebFilterChain securityWebFilterChain(ServerHttpSecurity http) {
        return http
                .csrf(ServerHttpSecurity.CsrfSpec::disable) // API sans cookie : jeton Bearer uniquement
                .cors(Customizer.withDefaults()) // regles definies dans CorsConfig
                .authorizeExchange(auth -> auth
                        .pathMatchers(HttpMethod.OPTIONS).permitAll()
                        // Reserve aux appels internes : jamais expose par la Gateway
                        .pathMatchers("/*/mcp/**", "/*/actuator/**", "/*/h2-console/**").denyAll()
                        .pathMatchers("/actuator/health").permitAll()
                        .anyExchange().authenticated())
                .oauth2ResourceServer(oauth2 -> oauth2.jwt(Customizer.withDefaults()))
                .build();
    }
}
