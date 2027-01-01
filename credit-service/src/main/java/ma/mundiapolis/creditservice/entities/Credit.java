package ma.mundiapolis.creditservice.entities;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class Credit {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(unique = true, nullable = false)
    private String reference;

    private Long customerId;
    private double amount;
    private Integer duration;
    private String type;

    /**
     * Conservé en String ("EN_ATTENTE", "ACCEPTEE", "REFUSEE") pour compatibilité totale avec l'existant.
     */
    private String status;

    @Enumerated(EnumType.STRING)
    private CreditChannel channel;

    private String decisionReason;
    private LocalDateTime createdAt;
    private LocalDateTime decidedAt;
}
