package org.mundiapolis.ebankservice.events;

import org.mundiapolis.ebankservice.entities.AccountOperation;
import org.mundiapolis.ebankservice.entities.OperationType;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.ZoneId;

/** Message publie dans Kafka. L'eventId permet au consommateur d'ignorer une republication. */
public record OperationEvent(String eventId, String accountId, OperationType type, BigDecimal amount, Instant date) {

    static OperationEvent from(AccountOperation o, ZoneId zone) {
        return new OperationEvent(o.getEventId(), o.getAccountId(), o.getType(),
                BigDecimal.valueOf(o.getAmount()), o.getOperationDate().atZone(zone).toInstant());
    }
}
