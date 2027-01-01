package ma.mundiapolis.creditservice.dto;

public record TelegramLinkGenerateRequest(
        Long customerId,
        String customerName
) {
}
