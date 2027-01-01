package ma.mundiapolis.creditservice.entities;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TelegramAccountLink {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long customerId;

    private String customerName;

    @Column(unique = true)
    private String linkCode;

    private LocalDateTime expiresAt;

    @Column(unique = true)
    private String telegramChatId;

    private String telegramUsername;
    private LocalDateTime linkedAt;
    private boolean linked;
}
