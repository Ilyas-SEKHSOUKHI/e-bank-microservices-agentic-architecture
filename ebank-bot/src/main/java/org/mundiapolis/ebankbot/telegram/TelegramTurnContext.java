package org.mundiapolis.ebankbot.telegram;

import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Contexte sécurisé par thread pour un tour de conversation Telegram.
 * Injecte de façon fiable le chatId vérifié et l'état de confirmation explicite
 * dans les appels d'outils MCP sans jamais faire confiance à un identifiant saisi dans le texte.
 */
public final class TelegramTurnContext {
    private static final ThreadLocal<TurnState> CURRENT = new ThreadLocal<>();

    private TelegramTurnContext() {
    }

    public record TurnState(
            String chatId,
            String username,
            boolean confirmationGranted,
            AtomicBoolean creditSubmitted
    ) {
        public TurnState(String chatId, String username, boolean confirmationGranted) {
            this(chatId, username, confirmationGranted, new AtomicBoolean(false));
        }
    }

    public static void set(String chatId, String username, boolean confirmationGranted) {
        CURRENT.set(new TurnState(chatId, username, confirmationGranted));
    }

    public static TurnState get() {
        return CURRENT.get();
    }

    public static void clear() {
        CURRENT.remove();
    }
}
