package org.mundiapolis.analyticsservice;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.kafka.annotation.EnableKafkaStreams;

import java.time.ZoneId;

@SpringBootApplication
@EnableKafkaStreams
public class AnalyticsServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(AnalyticsServiceApplication.class, args);
    }

    /** Fuseau utilise pour decouper les periodes. */
    @Bean
    ZoneId zone(@Value("${ebank.zone:Africa/Casablanca}") String zone) {
        return ZoneId.of(zone);
    }

}
