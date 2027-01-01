package org.mundiapolis.ebankservice;

import org.mundiapolis.ebankservice.entities.BankAccount;
import org.mundiapolis.ebankservice.entities.OperationType;
import org.mundiapolis.ebankservice.services.EbankService;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.openfeign.EnableFeignClients;
import org.springframework.context.annotation.Bean;

import java.time.LocalDateTime;
import java.time.YearMonth;

@SpringBootApplication
@EnableFeignClients
public class EbankServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(EbankServiceApplication.class, args);
    }

    @Bean
    CommandLineRunner commandLineRunner(EbankService ebankService) {
        return args -> {
            YearMonth currentMonth = YearMonth.now();
            YearMonth previousMonth = currentMonth.minusMonths(1);

            for (int i = 1; i <= 3; i++) {
                for (int j = 0; j < 5; j++) {
                    BankAccount saved = ebankService.save(BankAccount.builder()
                            .type(j % 2 == 0 ? "CURRENT-ACCOUNT" : "SAVING-ACCOUNT")
                            .balance(10000.0 + i * 2500.0 + j * 1500.0)
                            .customerId(i)
                            .build());

                    // Alimenter en opérations les 2 premiers comptes de chaque client
                    // (les comptes suivants restent sans opération pour démontrer le filtrage Spring Batch)
                    if (j < 2) {
                        LocalDateTime prevStart = previousMonth.atDay(5).atTime(10, 0);
                        ebankService.recordOperation(saved.getId(), OperationType.CREDIT, 4500.0 + i * 500.0,
                                "Virement salaire mensuel", prevStart);
                        ebankService.recordOperation(saved.getId(), OperationType.DEBIT, 1200.0 + j * 250.0,
                                "Loyer & charges", prevStart.plusDays(4));
                        ebankService.recordOperation(saved.getId(), OperationType.DEBIT, 350.0 + i * 50.0,
                                "Paiement carte bancaire", prevStart.plusDays(11));

                        LocalDateTime currStart = currentMonth.atDay(1).atTime(9, 30);
                        ebankService.recordOperation(saved.getId(), OperationType.CREDIT, 2000.0 + i * 300.0,
                                "Versement client", currStart);
                        ebankService.recordOperation(saved.getId(), OperationType.DEBIT, 420.0 + j * 100.0,
                                "Facture télécom & eau", currStart.plusHours(4));
                    }
                }
            }
        };
    }
}
