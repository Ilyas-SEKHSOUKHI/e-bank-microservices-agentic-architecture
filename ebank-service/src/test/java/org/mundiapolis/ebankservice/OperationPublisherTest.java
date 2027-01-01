package org.mundiapolis.ebankservice;

import org.junit.jupiter.api.Test;
import org.mundiapolis.ebankservice.entities.AccountOperation;
import org.mundiapolis.ebankservice.entities.OperationType;
import org.mundiapolis.ebankservice.events.OperationEvent;
import org.mundiapolis.ebankservice.events.OperationPublisher;
import org.mundiapolis.ebankservice.repository.AccountOperationRepository;
import org.springframework.kafka.core.KafkaTemplate;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.concurrent.CompletableFuture;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class OperationPublisherTest {

    private final AccountOperationRepository operations = mock(AccountOperationRepository.class);
    @SuppressWarnings("unchecked")
    private final KafkaTemplate<String, OperationEvent> kafka = mock(KafkaTemplate.class);
    private final OperationPublisher publisher = new OperationPublisher(operations, kafka, ZoneId.of("Africa/Casablanca"));
    private final AccountOperation operation = AccountOperation.builder().id(1L).eventId("evt-1").accountId("compte-1")
            .type(OperationType.DEBIT).amount(12.5).operationDate(LocalDateTime.of(2026, 12, 31, 23, 30)).build();

    @Test
    void operationStaysQueuedWhileKafkaIsDownThenIsPublishedWithTheSameEventId() {
        when(operations.findTop500ByPublishedFalseOrderByIdAsc()).thenReturn(List.of(operation));
        when(kafka.send(anyString(), anyString(), any())).thenReturn(CompletableFuture.failedFuture(new IllegalStateException("arrete")));
        publisher.publishPending();
        assertFalse(operation.isPublished());

        when(kafka.send(anyString(), anyString(), any())).thenReturn(CompletableFuture.completedFuture(null));
        publisher.publishPending();
        assertTrue(operation.isPublished());
        verify(kafka, times(2)).send(eq(OperationPublisher.TOPIC), eq("compte-1"), argThat(e -> e.eventId().equals("evt-1")
                && e.date().equals(LocalDateTime.of(2026, 12, 31, 23, 30).atZone(ZoneId.of("Africa/Casablanca")).toInstant())));
    }
}
