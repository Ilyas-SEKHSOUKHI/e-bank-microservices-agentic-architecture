package org.mundiapolis.ebankservice.entities;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Transient;
import lombok.*;
import org.mundiapolis.ebankservice.model.Customer;

import java.util.Date;
@Entity
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class BankAccount {
    @Id
    private String id;
    private Date createAt;
    private double balance;
    private String type;
    private long customerId;
    @Transient // Ce attribue X dans la BD
    private Customer customer;
}
