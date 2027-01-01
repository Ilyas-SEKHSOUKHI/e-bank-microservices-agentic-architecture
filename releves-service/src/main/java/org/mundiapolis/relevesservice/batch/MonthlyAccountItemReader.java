package org.mundiapolis.relevesservice.batch;

import org.mundiapolis.relevesservice.dto.AccountMonthlyActivityDto;
import org.mundiapolis.relevesservice.feign.EbankRestClient;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.batch.infrastructure.item.ItemReader;

import java.util.Iterator;
import java.util.List;

/**
 * ItemReader Spring Batch : récupère auprès de ebank-service les comptes ayant enregistré
 * au moins une opération au cours du mois passé en paramètre (YYYY-MM).
 */
public class MonthlyAccountItemReader implements ItemReader<AccountMonthlyActivityDto> {
    private static final Logger log = LoggerFactory.getLogger(MonthlyAccountItemReader.class);

    private final EbankRestClient ebankRestClient;
    private final String month;
    private Iterator<AccountMonthlyActivityDto> iterator;

    public MonthlyAccountItemReader(EbankRestClient ebankRestClient, String month) {
        this.ebankRestClient = ebankRestClient;
        this.month = month;
    }

    @Override
    public AccountMonthlyActivityDto read() {
        if (iterator == null) {
            List<AccountMonthlyActivityDto> activities = ebankRestClient.getMonthlyActivities(month);
            List<AccountMonthlyActivityDto> nonEmpty = activities == null
                    ? List.of()
                    : activities.stream()
                    .filter(a -> a.operations() != null && !a.operations().isEmpty())
                    .toList();
            log.info("Spring Batch ItemReader [month={}]: {} comptes actifs avec opérations trouvés.", month, nonEmpty.size());
            iterator = nonEmpty.iterator();
        }
        return iterator.hasNext() ? iterator.next() : null;
    }
}
