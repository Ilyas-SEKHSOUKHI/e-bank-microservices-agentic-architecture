package org.mundiapolis.analyticsservice;

import java.math.BigDecimal;
import java.time.Instant;

/** Evenement publie par ebank-service dans le topic operations-bancaires. */
public record OperationEvent(String eventId, String accountId, Type type, BigDecimal amount, Instant date) {
    public enum Type { DEBIT, CREDIT }
}
