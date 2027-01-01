package ma.mundiapolis.creditservice.dto;

public record TelegramLinkVerifyRequest(
        String linkCode,
        String telegramChatId,
        String telegramUsername
) {
}
