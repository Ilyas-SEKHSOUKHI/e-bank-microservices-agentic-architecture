package org.mundiapolis.ebankservice.dto;

import org.mundiapolis.ebankservice.entities.OperationType;

import java.time.LocalDateTime;

public record OperationRequest(
        OperationType type,
        double amount,
        String description,
        LocalDateTime operationDate
) {
}
