package org.mundiapolis.analyticsservice;

import org.apache.kafka.streams.KafkaStreams;
import org.apache.kafka.streams.StoreQueryParameters;
import org.apache.kafka.streams.errors.InvalidStateStoreException;
import org.apache.kafka.streams.state.QueryableStoreTypes;
import org.apache.kafka.streams.state.ReadOnlyKeyValueStore;
import org.springframework.http.HttpStatus;
import org.springframework.kafka.config.StreamsBuilderFactoryBean;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@RestController
public class AnalyticsRestController {
    private final StreamsBuilderFactoryBean streams;

    public AnalyticsRestController(StreamsBuilderFactoryBean streams) {
        this.streams = streams;
    }

    public record AccountStats(String period, String accountId, long count, BigDecimal debits, BigDecimal credits) {}

    /** Statistiques entre deux periodes incluses, ex. period=MOIS&from=2026-11&to=2026-12. */
    @GetMapping("/stats")
    @PreAuthorize("hasRole('CONSEILLER')")
    public List<AccountStats> stats(@RequestParam Period period, @RequestParam String from, @RequestParam String to) {
        List<AccountStats> result = new ArrayList<>();
        // Lecture directe du store Kafka Streams (interactive query) ; '}' suit '|' et couvre tous les comptes de "to"
        try (var entries = store().range(period + "|" + from, period + "|" + to + "}")) {
            entries.forEachRemaining(entry -> {
                String[] key = entry.key.split("\\|");
                result.add(new AccountStats(key[1], key[2], entry.value.count(), entry.value.debits(), entry.value.credits()));
            });
        }
        return result;
    }

    private ReadOnlyKeyValueStore<String, OperationStats> store() {
        KafkaStreams kafkaStreams = streams.getKafkaStreams();
        try {
            if (kafkaStreams != null) {
                return kafkaStreams.store(StoreQueryParameters.fromNameAndType(
                        OperationTopology.STATS_STORE, QueryableStoreTypes.keyValueStore()));
            }
        } catch (InvalidStateStoreException e) {
            // demarrage ou reequilibrage en cours : 503 ci-dessous
        }
        throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Les statistiques sont en cours de chargement");
    }
}
