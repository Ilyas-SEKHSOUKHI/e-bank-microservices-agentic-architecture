package org.mundiapolis.ebankservice.events;

import org.apache.kafka.clients.admin.NewTopic;
import org.mundiapolis.ebankservice.entities.AccountOperation;
import org.mundiapolis.ebankservice.repository.AccountOperationRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.kafka.config.TopicBuilder;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Async;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;

import java.time.ZoneId;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Publie dans Kafka les operations enregistrees (motif "outbox" : la table des operations sert de file).
 * Une operation n'est marquee publiee qu'apres l'acquittement du broker. Si Kafka est indisponible,
 * l'operation bancaire aboutit quand meme et l'evenement part au passage suivant.
 */
@Component
public class OperationPublisher {
    public static final String TOPIC = "operations-bancaires";
    private static final Logger log = LoggerFactory.getLogger(OperationPublisher.class);

    private final AccountOperationRepository operations;
    private final KafkaTemplate<String, OperationEvent> kafka;
    private final ZoneId zone;
    private final AtomicBoolean waiting = new AtomicBoolean();

    public OperationPublisher(AccountOperationRepository operations, KafkaTemplate<String, OperationEvent> kafka, ZoneId zone) {
        this.operations = operations;
        this.kafka = kafka;
        this.zone = zone;
    }

    /** Apres le commit : jamais d'evenement pour une operation annulee. */
    @Async
    @TransactionalEventListener
    public void onOperationSaved(OperationSaved event) {
        // Un seul passage en attente a la fois : il traitera aussi les operations arrivees entre-temps
        if (waiting.compareAndSet(false, true)) {
            publishPending();
        }
    }

    @Scheduled(fixedDelayString = "${ebank.operations.retry-delay:10s}")
    public synchronized void publishPending() {
        waiting.set(false);
        List<AccountOperation> pending = operations.findTop500ByPublishedFalseOrderByIdAsc();
        if (pending.isEmpty()) {
            return;
        }
        try {
            // Cle = compte : les operations d'un meme compte restent ordonnees
            var sends = pending.stream().map(o -> kafka.send(TOPIC, o.getAccountId(), OperationEvent.from(o, zone))).toList();
            for (var send : sends) {
                send.get(10, TimeUnit.SECONDS);
            }
            pending.forEach(o -> o.setPublished(true));
            operations.saveAll(pending);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } catch (Exception e) {
            log.warn("Kafka indisponible, {} operation(s) seront republiees : {}", pending.size(), e.getMessage());
        }
    }

    @org.springframework.context.annotation.Configuration
    static class TopicConfiguration {
        @Bean
        NewTopic operationsTopic() {
            return TopicBuilder.name(TOPIC).partitions(3).replicas(1).build();
        }
    }
}
