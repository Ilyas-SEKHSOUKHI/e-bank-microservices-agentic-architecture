package org.mundiapolis.ebankservice;

import org.mundiapolis.ebankservice.entities.BankAccount;
import org.mundiapolis.ebankservice.entities.OperationType;
import org.mundiapolis.ebankservice.services.EbankService;
import org.mundiapolis.ebankservice.repository.BankAccountRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.annotation.EnableScheduling;
import java.nio.charset.StandardCharsets;
import java.time.ZoneId;
import java.util.Arrays;
import java.util.Date;
import java.util.UUID;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.openfeign.EnableFeignClients;
import org.springframework.context.annotation.Bean;

import java.time.LocalDateTime;
import java.time.YearMonth;

@SpringBootApplication
@EnableFeignClients
@EnableScheduling
@EnableAsync
public class EbankServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(EbankServiceApplication.class, args);
    }

    @Bean
    CommandLineRunner commandLineRunner(EbankService ebankService, BankAccountRepository accountRepository, ZoneId zone) {
        return args -> {
            if (accountRepository.count() > 0) {
                return; // base persistante deja initialisee
            }
            YearMonth currentMonth = YearMonth.now(zone);
            YearMonth previousMonth = currentMonth.minusMonths(1);

            for (int i = 1; i <= 3; i++) {
                for (int j = 0; j < 5; j++) {
                    BankAccount saved = accountRepository.save(BankAccount.builder()
                            .id(stableId("compte", i, j))
                            .createAt(new Date())
                            .type(j % 2 == 0 ? "CURRENT-ACCOUNT" : "SAVING-ACCOUNT")
                            .balance(10000.0 + i * 2500.0 + j * 1500.0)
                            .customerId(i)
                            .build());

                    // Alimenter en opérations les 2 premiers comptes de chaque client
                    // (les comptes suivants restent sans opération pour démontrer le filtrage Spring Batch)
                    if (j < 2) {
                        LocalDateTime prevStart = previousMonth.atDay(5).atTime(10, 0);
                        ebankService.recordOperation(saved.getId(), OperationType.CREDIT, 4500.0 + i * 500.0,
                                "Virement salaire mensuel", prevStart, stableId("operation", saved.getId(), previousMonth, 1));
                        ebankService.recordOperation(saved.getId(), OperationType.DEBIT, 1200.0 + j * 250.0,
                                "Loyer & charges", prevStart.plusDays(4), stableId("operation", saved.getId(), previousMonth, 2));
                        ebankService.recordOperation(saved.getId(), OperationType.DEBIT, 350.0 + i * 50.0,
                                "Paiement carte bancaire", prevStart.plusDays(11), stableId("operation", saved.getId(), previousMonth, 3));

                        LocalDateTime currStart = currentMonth.atDay(1).atTime(9, 30);
                        ebankService.recordOperation(saved.getId(), OperationType.CREDIT, 2000.0 + i * 300.0,
                                "Versement client", currStart, stableId("operation", saved.getId(), currentMonth, 4));
                        ebankService.recordOperation(saved.getId(), OperationType.DEBIT, 420.0 + j * 100.0,
                                "Facture télécom & eau", currStart.plusHours(4), stableId("operation", saved.getId(), currentMonth, 5));
                    }
                }
            }
        };
    }

    /**
     * Identifiants identiques d'un demarrage a l'autre : avec une base en memoire, les evenements
     * republies apres un redemarrage sont reconnus comme des doublons par analytics-service.
     */
    private static String stableId(Object... parts) {
        return UUID.nameUUIDFromBytes(Arrays.toString(parts).getBytes(StandardCharsets.UTF_8)).toString();
    }

    /** Fuseau de reference de la banque : dates des operations et bornes des mois. */
    @Bean
    ZoneId zone(@Value("${ebank.zone:Africa/Casablanca}") String zone) {
        return ZoneId.of(zone);
    }
}
