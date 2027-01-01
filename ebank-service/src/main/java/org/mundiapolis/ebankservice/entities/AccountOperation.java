package org.mundiapolis.ebankservice.entities;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AccountOperation {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String accountId;
    private LocalDateTime operationDate;
    private double amount;
    @Enumerated(EnumType.STRING)
    private OperationType type;
    private String description;

    /** Identifiant de l'evenement Kafka, stable si l'operation est publiee plusieurs fois. */
    @JsonIgnore
    @Column(unique = true, nullable = false, updatable = false)
    private String eventId;

    /** Vrai une fois l'evenement acquitte par Kafka. */
    @JsonIgnore
    private boolean published;
}
