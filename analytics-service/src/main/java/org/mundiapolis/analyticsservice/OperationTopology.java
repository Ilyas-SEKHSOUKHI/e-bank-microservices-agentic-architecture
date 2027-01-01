package org.mundiapolis.analyticsservice;

import org.apache.kafka.clients.admin.NewTopic;
import org.apache.kafka.common.serialization.Serde;
import org.apache.kafka.common.serialization.Serdes;
import org.apache.kafka.streams.KeyValue;
import org.apache.kafka.streams.StreamsBuilder;
import org.apache.kafka.streams.kstream.*;
import org.apache.kafka.streams.processor.api.FixedKeyProcessor;
import org.apache.kafka.streams.processor.api.FixedKeyProcessorContext;
import org.apache.kafka.streams.processor.api.FixedKeyRecord;
import org.apache.kafka.streams.state.Stores;
import org.apache.kafka.streams.state.WindowStore;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;
import org.springframework.kafka.support.serializer.JacksonJsonSerde;

import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.util.Arrays;

/**
 * operations-bancaires (cle = compte) -> suppression des doublons -> nombre, debits et credits par compte et par periode.
 *
 * La periode fait partie de la cle au lieu d'utiliser des fenetres temporelles : une operation publiee en retard
 * (Kafka indisponible) est toujours comptee dans sa vraie periode, et les mois calendaires sont exacts.
 */
@Configuration
public class OperationTopology {
    public static final String TOPIC = "operations-bancaires";
    public static final String STATS_STORE = "statistiques-operations";
    private static final String SEEN_STORE = "evenements-traites";
    /** Un evenement n'est republie que peu apres le premier envoi : 7 jours suffisent largement. */
    private static final Duration SEEN_RETENTION = Duration.ofDays(7);

    private final ZoneId zone;

    public OperationTopology(ZoneId zone) {
        this.zone = zone;
    }

    @Bean
    NewTopic operationsTopic() {
        return TopicBuilder.name(TOPIC).partitions(3).replicas(1).build();
    }

    @Autowired
    public void build(StreamsBuilder builder) {
        Serde<OperationEvent> eventSerde = new JacksonJsonSerde<>(OperationEvent.class).ignoreTypeHeaders().noTypeInfo();
        Serde<OperationStats> statsSerde = new JacksonJsonSerde<>(OperationStats.class).ignoreTypeHeaders().noTypeInfo();

        builder.addStateStore(Stores.windowStoreBuilder(
                Stores.persistentWindowStore(SEEN_STORE, SEEN_RETENTION, SEEN_RETENTION, false),
                Serdes.String(), Serdes.Boolean()));

        builder.stream(TOPIC, Consumed.with(Serdes.String(), eventSerde))
                .processValues(Deduplicate::new, SEEN_STORE)
                .flatMap((accountId, event) -> Arrays.stream(Period.values())
                        .map(p -> KeyValue.pair(p.key(event.date(), zone, accountId), event)).toList())
                .groupByKey(Grouped.with(Serdes.String(), eventSerde))
                .aggregate(() -> OperationStats.EMPTY, (key, event, stats) -> stats.add(event),
                        Materialized.<String, OperationStats, org.apache.kafka.streams.state.KeyValueStore<org.apache.kafka.common.utils.Bytes, byte[]>>as(STATS_STORE)
                                .withKeySerde(Serdes.String()).withValueSerde(statsSerde));
    }

    /** ebank-service garantit "au moins une fois" : le meme evenement peut arriver deux fois. */
    private static class Deduplicate implements FixedKeyProcessor<String, OperationEvent, OperationEvent> {
        private FixedKeyProcessorContext<String, OperationEvent> context;
        private WindowStore<String, Boolean> seen;

        @Override
        public void init(FixedKeyProcessorContext<String, OperationEvent> context) {
            this.context = context;
            this.seen = context.getStateStore(SEEN_STORE);
        }

        @Override
        public void process(FixedKeyRecord<String, OperationEvent> message) {
            String eventId = message.value().eventId();
            Instant now = Instant.ofEpochMilli(message.timestamp());
            try (var previous = seen.fetch(eventId, now.minus(SEEN_RETENTION), now.plus(SEEN_RETENTION))) {
                if (previous.hasNext()) {
                    return;
                }
            }
            seen.put(eventId, true, message.timestamp());
            context.forward(message);
        }
    }

}
