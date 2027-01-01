package ma.mundiapolis.creditservice;

import ma.mundiapolis.creditservice.entities.Credit;
import ma.mundiapolis.creditservice.entities.CreditChannel;
import ma.mundiapolis.creditservice.entities.CreditStatus;
import ma.mundiapolis.creditservice.repository.CreditRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

import java.time.LocalDateTime;

@SpringBootApplication
public class CreditServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(CreditServiceApplication.class, args);
    }

    @Bean
    CommandLineRunner seedCredits(CreditRepository creditRepository) {
        return args -> {
            if (creditRepository.count() > 0) {
                return;
            }
            LocalDateTime now = LocalDateTime.now();

            creditRepository.save(Credit.builder()
                    .reference("CRD-2026-DEMO0001")
                    .customerId(1L)
                    .amount(45000.0)
                    .duration(36)
                    .type("CREDIT_AUTO")
                    .status(CreditStatus.ACCEPTEE.name())
                    .channel(CreditChannel.ANGULAR)
                    .decisionReason("Capacité de remboursement vérifiée et dossier complet.")
                    .createdAt(now.minusDays(5))
                    .decidedAt(now.minusDays(5).plusHours(4))
                    .build());

            creditRepository.save(Credit.builder()
                    .reference("CRD-2026-DEMO0002")
                    .customerId(2L)
                    .amount(180000.0)
                    .duration(120)
                    .type("CREDIT_IMMOBILIER")
                    .status(CreditStatus.REFUSEE.name())
                    .channel(CreditChannel.TELEGRAM)
                    .decisionReason("Taux d'endettement supérieur au seuil autorisé.")
                    .createdAt(now.minusDays(3))
                    .decidedAt(now.minusDays(3).plusHours(8))
                    .build());

            creditRepository.save(Credit.builder()
                    .reference("CRD-2026-DEMO0003")
                    .customerId(3L)
                    .amount(25000.0)
                    .duration(24)
                    .type("CREDIT_CONSOMMATION")
                    .status(CreditStatus.EN_ATTENTE.name())
                    .channel(CreditChannel.ANGULAR)
                    .createdAt(now.minusHours(6))
                    .build());
        };
    }
}
