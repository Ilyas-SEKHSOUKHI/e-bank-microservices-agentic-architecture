package org.mundiapolis.analyticsservice;

import org.apache.kafka.common.serialization.StringSerializer;
import org.apache.kafka.streams.StreamsBuilder;
import org.apache.kafka.streams.StreamsConfig;
import org.apache.kafka.streams.TopologyTestDriver;
import org.apache.kafka.streams.state.KeyValueStore;
import org.junit.jupiter.api.Test;
import org.springframework.kafka.support.serializer.JacksonJsonSerializer;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.ZoneId;
import java.util.Map;
import java.util.Properties;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mundiapolis.analyticsservice.OperationEvent.Type.CREDIT;
import static org.mundiapolis.analyticsservice.OperationEvent.Type.DEBIT;

class OperationTopologyTest {

    private static OperationEvent event(String id, OperationEvent.Type type, String amount, String date) {
        return new OperationEvent(id, "A", type, new BigDecimal(amount), Instant.parse(date));
    }

    @Test
    void cumuleParPeriodeIgnoreLesDoublonsEtCompteLesEvenementsEnRetard() {
        StreamsBuilder builder = new StreamsBuilder();
        new OperationTopology(ZoneId.of("UTC")).build(builder);
        Properties config = new Properties();
        config.putAll(Map.of(StreamsConfig.APPLICATION_ID_CONFIG, "test", StreamsConfig.BOOTSTRAP_SERVERS_CONFIG, "unused:9092"));

        try (var driver = new TopologyTestDriver(builder.build(), config);
             var serializer = new JacksonJsonSerializer<OperationEvent>().noTypeInfo()) {
            var topic = driver.createInputTopic(OperationTopology.TOPIC, new StringSerializer(), serializer);
            topic.pipeInput("A", event("1", CREDIT, "100.10", "2026-12-05T10:00:00Z"));
            topic.pipeInput("A", event("2", DEBIT, "30.05", "2026-12-05T11:00:00Z"));
            topic.pipeInput("A", event("2", DEBIT, "30.05", "2026-12-05T11:00:00Z")); // doublon
            topic.pipeInput("A", event("3", DEBIT, "1.00", "2026-10-01T11:00:00Z"));  // en retard

            KeyValueStore<String, OperationStats> store = driver.getKeyValueStore(OperationTopology.STATS_STORE);
            assertThat(store.get("JOUR|2026-12-05|A")).isEqualTo(
                    new OperationStats(2, new BigDecimal("30.05"), new BigDecimal("100.10")));
            assertThat(store.get("MOIS|2026-12|A").count()).isEqualTo(2);
            assertThat(store.get("MOIS|2026-10|A").debits()).isEqualByComparingTo("1.00");
        }
    }
}
