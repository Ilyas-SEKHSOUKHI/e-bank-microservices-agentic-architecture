package ma.mundiapolis.creditservice.dto;

public record DecisionRequest(
        String status,
        String reason
) {
}
