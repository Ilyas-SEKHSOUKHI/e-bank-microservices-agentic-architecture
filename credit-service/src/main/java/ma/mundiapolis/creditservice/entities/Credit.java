package ma.mundiapolis.creditservice.entities;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import lombok.*;
@Entity @Getter @Setter @AllArgsConstructor @NoArgsConstructor @Builder
public class Credit {
    @Id @GeneratedValue
    private Long id;
    private Long customerId;
    private double amount;
    private Integer duration;
    private String type;
    private String status;
}
