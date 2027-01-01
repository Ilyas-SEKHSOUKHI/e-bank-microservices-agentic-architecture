package org.mundiapolis.relevesservice.entities;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(
        name = "monthly_statement",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_account_statement_month",
                columnNames = {"accountId", "statementMonth"}
        )
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MonthlyStatement {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String accountId;

    @Column(nullable = false)
    private Long customerId;

    private String accountType;

    @Column(nullable = false)
    private String statementMonth;

    private double openingBalance;
    private double closingBalance;
    private double totalCredits;
    private double totalDebits;
    private int operationCount;
    private LocalDateTime generatedAt;

    @Builder.Default
    @OneToMany(mappedBy = "statement", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    @OrderBy("operationDate ASC")
    private List<StatementOperationLine> operations = new ArrayList<>();

    public void addOperation(StatementOperationLine line) {
        line.setStatement(this);
        this.operations.add(line);
    }
}
