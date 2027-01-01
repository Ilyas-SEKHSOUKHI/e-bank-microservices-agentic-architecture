package org.mundiapolis.ebankbot.telegram;

import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import org.mundiapolis.ebankbot.agents.EbankAIAgent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.content.Media;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.stereotype.Component;
import org.springframework.util.MimeTypeUtils;
import org.springframework.util.StringUtils;
import org.telegram.telegrambots.client.okhttp.OkHttpTelegramClient;
import org.telegram.telegrambots.longpolling.TelegramBotsLongPollingApplication;
import org.telegram.telegrambots.longpolling.util.DefaultLongPollingUpdateConsumer;
import org.telegram.telegrambots.meta.api.methods.ActionType;
import org.telegram.telegrambots.meta.api.methods.GetFile;
import org.telegram.telegrambots.meta.api.methods.send.SendChatAction;
import org.telegram.telegrambots.meta.api.methods.send.SendMessage;
import org.telegram.telegrambots.meta.api.objects.File;
import org.telegram.telegrambots.meta.api.objects.Update;
import org.telegram.telegrambots.meta.api.objects.message.Message;
import org.telegram.telegrambots.meta.api.objects.photo.PhotoSize;
import org.telegram.telegrambots.meta.exceptions.TelegramApiException;
import org.telegram.telegrambots.meta.generics.TelegramClient;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

@Component
public class TelegramBot extends DefaultLongPollingUpdateConsumer {
    private static final Logger log = LoggerFactory.getLogger(TelegramBot.class);
    private static final int TELEGRAM_MAX_LENGTH = 4000;

    private final EbankAIAgent ebankAiAgent;
    private final TelegramConfirmationService confirmationService;
    private final String telegramBotToken;
    private TelegramBotsLongPollingApplication botsApplication;
    private TelegramClient telegramClient;

    public TelegramBot(EbankAIAgent ebankAiAgent,
                       TelegramConfirmationService confirmationService,
                       @Value("${telegram.bot.token:}") String telegramBotToken) {
        this.ebankAiAgent = ebankAiAgent;
        this.confirmationService = confirmationService;
        this.telegramBotToken = telegramBotToken;
    }

    @PostConstruct
    public void start() {
        if (!StringUtils.hasText(telegramBotToken)) {
            log.warn("TELEGRAM_BOT_TOKEN is not configured; Telegram bot listener will not start.");
            return;
        }
        try {
            this.telegramClient = new OkHttpTelegramClient(telegramBotToken);
            this.botsApplication = new TelegramBotsLongPollingApplication();
            this.botsApplication.registerBot(telegramBotToken, this);
            log.info("Telegram bot registered and listening for messages.");
        } catch (Exception e) {
            log.error("Failed to start Telegram bot: {}", e.getMessage(), e);
        }
    }

    @PreDestroy
    public void stop() {
        if (this.botsApplication != null) {
            try {
                this.botsApplication.close();
            } catch (Exception e) {
                log.warn("Error closing Telegram bot application: {}", e.getMessage());
            }
        }
        super.close();
    }

    @Override
    public void consume(Update update) {
        if (update == null || !update.hasMessage()) {
            return;
        }
        Message message = update.getMessage();
        Long chatId = message.getChatId();
        String chatIdStr = String.valueOf(chatId);
        String username = message.getFrom() != null && StringUtils.hasText(message.getFrom().getUserName())
                ? message.getFrom().getUserName()
                : (message.getFrom() != null ? message.getFrom().getFirstName() : "telegram-user");
        String rawText = message.hasText() ? message.getText().trim() : (message.getCaption() != null ? message.getCaption().trim() : "");

        if ("/start".equalsIgnoreCase(rawText)) {
            confirmationService.clear(chatIdStr);
            sendTextMessage(chatId, """
                    Bonjour ! Je suis votre assistant bancaire E-Bank.
                    Commandes utiles :
                    • /link <CODE> : associer votre compte Telegram à votre espace E-Bank (code généré depuis Angular)
                    • /mescredits : consulter le statut de vos demandes de crédit
                    • /cancel : annuler une demande de crédit en cours avant confirmation
                    Vous pouvez aussi me demander en langage naturel de déposer une demande de crédit ou de consulter vos comptes.""");
            return;
        }

        if (confirmationService.isExplicitCancellation(rawText) && confirmationService.isAwaitingConfirmation(chatIdStr)) {
            confirmationService.clear(chatIdStr);
            sendTextMessage(chatId, "Opération annulée. Aucune demande de crédit n'a été créée.");
            return;
        }

        if ("/cancel".equalsIgnoreCase(rawText)) {
            confirmationService.clear(chatIdStr);
            sendTextMessage(chatId, "Aucune demande de crédit en cours n'a été soumise.");
            return;
        }

        boolean confirmationGranted = confirmationService.evaluateTurnConfirmation(chatIdStr, rawText);
        String normalizedText = rewriteShortcutCommands(rawText);

        try {
            sendTypingAction(chatId);
            Prompt prompt = buildPrompt(message, normalizedText);
            if (prompt == null) {
                return;
            }

            TelegramTurnContext.set(chatIdStr, username, confirmationGranted);
            String response;
            boolean submitted;
            try {
                response = ebankAiAgent.chat(prompt, "tg-" + chatIdStr);
                TelegramTurnContext.TurnState state = TelegramTurnContext.get();
                submitted = state != null && state.creditSubmitted().get();
            } finally {
                TelegramTurnContext.clear();
            }

            if (!submitted && responseAsksForCreditConfirmation(response)) {
                confirmationService.markAwaitingConfirmation(chatIdStr);
            }

            for (String chunk : splitMessage(response)) {
                sendTextMessage(chatId, chunk);
            }
        } catch (Exception e) {
            log.error("Error handling Telegram message: {}", e.getMessage(), e);
            sendTextMessage(chatId, "Désolé, une erreur s'est produite lors du traitement de votre demande.");
        }
    }

    static String rewriteShortcutCommands(String rawText) {
        if (!StringUtils.hasText(rawText)) {
            return rawText;
        }
        String trimmed = rawText.trim();
        if (trimmed.toLowerCase(Locale.ROOT).startsWith("/link")) {
            String code = trimmed.length() > 5 ? trimmed.substring(5).trim() : "";
            if (code.isEmpty()) {
                return "Je veux lier mon compte Telegram mais je n'ai pas fourni de code. Explique-moi comment générer un code dans Angular puis envoyer /link <CODE>.";
            }
            return "Associe mon compte Telegram avec le code de liaison : " + code;
        }
        if ("/mescredits".equalsIgnoreCase(trimmed)) {
            return "Affiche la liste et le statut détaillé de toutes mes demandes de crédit.";
        }
        return trimmed;
    }

    static boolean responseAsksForCreditConfirmation(String response) {
        if (!StringUtils.hasText(response)) {
            return false;
        }
        String lower = response.toLowerCase(Locale.ROOT);
        boolean mentionsConfirmation = lower.contains("confirmer") || lower.contains("confirmation");
        boolean mentionsRecapOrCredit = lower.contains("récapitulatif")
                || lower.contains("recapitulatif")
                || lower.contains("demande de crédit")
                || lower.contains("demande de credit");
        return mentionsConfirmation && mentionsRecapOrCredit;
    }

    private Prompt buildPrompt(Message message, String textOverride) throws Exception {
        List<Media> mediaList = new ArrayList<>();
        if (message.hasPhoto() && !message.getPhoto().isEmpty()) {
            PhotoSize largest = message.getPhoto().stream()
                    .max(Comparator.comparingInt(p -> p.getFileSize() != null ? p.getFileSize() : 0))
                    .orElse(message.getPhoto().get(message.getPhoto().size() - 1));
            File tgFile = telegramClient.execute(new GetFile(largest.getFileId()));
            try (InputStream is = telegramClient.downloadFileAsStream(tgFile)) {
                byte[] bytes = is.readAllBytes();
                mediaList.add(new Media(MimeTypeUtils.IMAGE_JPEG, new ByteArrayResource(bytes)));
            }
        }

        String text = StringUtils.hasText(textOverride) ? textOverride
                : (message.hasText() ? message.getText() : message.getCaption());
        if (!StringUtils.hasText(text) && mediaList.isEmpty()) {
            return null;
        }
        if (!StringUtils.hasText(text)) {
            text = "Analyse cette image en lien avec les clients, comptes ou demandes de crédit E-Bank.";
        }

        if (mediaList.isEmpty()) {
            return new Prompt(text);
        }
        UserMessage userMessage = UserMessage.builder()
                .text(text)
                .media(mediaList)
                .build();
        return new Prompt(userMessage);
    }

    private void sendTypingAction(Long chatId) {
        try {
            SendChatAction action = SendChatAction.builder()
                    .chatId(chatId.toString())
                    .action(ActionType.TYPING.toString())
                    .build();
            telegramClient.execute(action);
        } catch (TelegramApiException e) {
            log.debug("Could not send typing action: {}", e.getMessage());
        }
    }

    private void sendTextMessage(Long chatId, String text) {
        try {
            SendMessage sendMessage = SendMessage.builder()
                    .chatId(chatId.toString())
                    .text(text)
                    .build();
            telegramClient.execute(sendMessage);
        } catch (TelegramApiException e) {
            log.error("Failed to send Telegram message: {}", e.getMessage(), e);
        }
    }

    static List<String> splitMessage(String text) {
        List<String> chunks = new ArrayList<>();
        if (!StringUtils.hasText(text)) {
            chunks.add("Je ne sais pas.");
            return chunks;
        }
        int start = 0;
        while (start < text.length()) {
            int end = Math.min(start + TELEGRAM_MAX_LENGTH, text.length());
            if (end < text.length()) {
                int lastNewline = text.lastIndexOf('\n', end);
                if (lastNewline > start) {
                    end = lastNewline + 1;
                }
            }
            chunks.add(text.substring(start, end).trim());
            start = end;
        }
        return chunks;
    }
}
