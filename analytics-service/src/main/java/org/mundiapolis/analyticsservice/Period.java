package org.mundiapolis.analyticsservice;

import java.time.Instant;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneId;

/** Granularite des statistiques. La periode est un texte triable : 2026-12-31 ou 2026-12. */
public enum Period {
    JOUR, MOIS;

    public String of(Instant date, ZoneId zone) {
        LocalDate day = LocalDate.ofInstant(date, zone);
        return this == JOUR ? day.toString() : YearMonth.from(day).toString();
    }

    /** Cle du store : type de periode | periode | compte. */
    public String key(Instant date, ZoneId zone, String accountId) {
        return this + "|" + of(date, zone) + "|" + accountId;
    }
}
