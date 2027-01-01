package org.mundiapolis.relevesservice.dto;

import java.time.LocalDateTime;

public record AccountOperationDto(
        Long id,
        String accountId,
        LocalDateTime operationDate,
        double amount,
        String type,
        String description
) {
}
