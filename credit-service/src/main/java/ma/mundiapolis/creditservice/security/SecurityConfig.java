package ma.mundiapolis.creditservice.security;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.annotation.web.configurers.HeadersConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.server.resource.web.authentication.BearerTokenAuthenticationFilter;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.http.HttpMethod;

/** Serveur de ressources OAuth 2.0 : les roles viennent du claim "roles" du JWT Keycloak. */
@Configuration
@OpenAPIDefinition(security = @SecurityRequirement(name = "keycloak"))
@SecurityScheme(name = "keycloak", type = SecuritySchemeType.HTTP, scheme = "bearer", bearerFormat = "JWT")
public class SecurityConfig {

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        return http
                .csrf(AbstractHttpConfigurer::disable) // API sans cookie : jeton Bearer uniquement
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .headers(h -> h.frameOptions(HeadersConfigurer.FrameOptionsConfig::sameOrigin)) // console H2
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/v3/api-docs/**", "/swagger-ui/**", "/swagger-ui.html",
                                "/h2-console/**", "/actuator/health", "/error").permitAll()
                        // Chatbot uniquement : outils MCP et recherche du client associe a une conversation
                        .requestMatchers("/mcp/**", "/telegram-links/verify", "/telegram-links/chat/**").hasRole("BOT")
                        .requestMatchers(HttpMethod.POST, "/credits", "/telegram-links/generate").hasRole("CLIENT")
                        .requestMatchers("/credits/stats").hasRole("CONSEILLER")
                        .requestMatchers(HttpMethod.GET, "/credits").hasRole("CONSEILLER")
                        .requestMatchers(HttpMethod.PATCH).hasRole("CONSEILLER")
                        .requestMatchers(HttpMethod.PUT).hasRole("CONSEILLER")
                        .anyRequest().hasAnyRole("CLIENT", "CONSEILLER"))
                .oauth2ResourceServer(oauth2 -> oauth2.jwt(Customizer.withDefaults()))
                .addFilterAfter(new JwtIdentityFilter(), BearerTokenAuthenticationFilter.class)
                .build();
    }

}
