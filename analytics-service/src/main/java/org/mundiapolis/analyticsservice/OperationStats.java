package org.mundiapolis.analyticsservice;

import java.math.BigDecimal;

public record OperationStats(long count, BigDecimal debits, BigDecimal credits) {
    public static final OperationStats EMPTY = new OperationStats(0, BigDecimal.ZERO, BigDecimal.ZERO);

    public OperationStats add(OperationEvent event) {
        return event.type() == OperationEvent.Type.DEBIT
                ? new OperationStats(count + 1, debits.add(event.amount()), credits)
                : new OperationStats(count + 1, debits, credits.add(event.amount()));
    }
}
