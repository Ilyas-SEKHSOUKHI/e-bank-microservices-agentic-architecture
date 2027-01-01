package org.mundiapolis.ebankbot.telegram;

import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Gère l'état de confirmation explicite avant le dépôt d'une demande de crédit depuis Telegram.
 * Un échange interrompu, annulé ou qui change de sujet avant confirmation ne crée aucune demande.
 */
@Service
public class TelegramConfirmationService {
    private static final Duration CONFIRMATION_TTL = Duration.ofMinutes(10);

    private static final Set<String> EXPLICIT_CONFIRMATIONS = Set.of(
            "oui", "confirmer", "confirme", "je confirme", "valider", "je valide",
            "oui je confirme", "oui confirmer", "oui valider", "ok je confirme",
            "d'accord", "daccord", "yes", "confirm", "ok confirmer"
    );

    private static final Set<String> EXPLICIT_CANCELLATIONS = Set.of(
            "non", "annuler", "annule", "j'annule", "stop", "abandonner",
            "cancel", "no", "/cancel"
    );

    private final Map<String, Instant> awaitingConfirmation = new ConcurrentHashMap<>();

    public void markAwaitingConfirmation(String chatId) {
        if (chatId != null && !chatId.isBlank()) {
            awaitingConfirmation.put(chatId, Instant.now());
        }
    }

    public boolean isAwaitingConfirmation(String chatId) {
        if (chatId == null || chatId.isBlank()) {
            return false;
        }
        Instant since = awaitingConfirmation.get(chatId);
        if (since == null) {
            return false;
        }
        if (Duration.between(since, Instant.now()).compareTo(CONFIRMATION_TTL) > 0) {
            awaitingConfirmation.remove(chatId);
            return false;
        }
        return true;
    }

    public void clear(String chatId) {
        if (chatId != null) {
            awaitingConfirmation.remove(chatId);
        }
    }

    public boolean isExplicitConfirmation(String userMessage) {
        String normalized = normalize(userMessage);
        if (normalized.isEmpty()) {
            return false;
        }
        return EXPLICIT_CONFIRMATIONS.contains(normalized);
    }

    public boolean isExplicitCancellation(String userMessage) {
        String normalized = normalize(userMessage);
        if (normalized.isEmpty()) {
            return false;
        }
        return EXPLICIT_CANCELLATIONS.contains(normalized);
    }

    /**
     * Évalue si le message courant autorise l'appel MCP submitTelegramCreditRequest.
     * Si l'utilisateur attendait une confirmation mais envoie autre chose qu'une confirmation explicite
     * (annulation ou changement de sujet), l'attente est réinitialisée.
     */
    public boolean evaluateTurnConfirmation(String chatId, String userMessage) {
        if (!isAwaitingConfirmation(chatId)) {
            return false;
        }
        if (isExplicitConfirmation(userMessage)) {
            return true;
        }
        // Interruption, annulation ou changement de sujet : annuler la confirmation en attente
        clear(chatId);
        return false;
    }

    private String normalize(String text) {
        if (text == null) {
            return "";
        }
        return text.trim()
                .toLowerCase(Locale.ROOT)
                .replaceAll("[!.,?;:]+", " ")
                .replaceAll("\\s+", " ")
                .trim();
    }
}
