package org.mundiapolis.relevesservice;

import org.mundiapolis.relevesservice.entities.MonthlyStatement;
import org.mundiapolis.relevesservice.repository.MonthlyStatementRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.time.YearMonth;

@SpringBootTest(properties = {
        "spring.cloud.discovery.enabled=false",
        "eureka.client.enabled=false"
})
@AutoConfigureMockMvc
class StatementSecurityTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private MonthlyStatementRepository statements;

    @Test
    void clientDownloadsOnlyTheirOwnStatementsEvenWithForgedHeaders() throws Exception {
        Long id = statements.save(MonthlyStatement.builder().accountId("ACC-SEC").customerId(1L).statementMonth("2026-10").build()).getId();
        mvc.perform(get("/statements/" + id + "/download").with(client(1))).andExpect(status().isOk());
        mvc.perform(get("/statements/" + id + "/download").with(client(2)).header("X-Customer-Id", "1").header("X-User-Role", "CONSEILLER"))
                .andExpect(status().isForbidden());
        mvc.perform(get("/statements/customer/1").with(client(2)).header("X-Customer-Id", "1")).andExpect(status().isForbidden());
        mvc.perform(get("/statements/" + id)).andExpect(status().isUnauthorized());
        mvc.perform(get("/statements/" + id).with(role("BOT"))).andExpect(status().isForbidden());
    }

    @Test
    void onlyAdvisorGeneratesAndOnlyForAFinishedMonth() throws Exception {
        mvc.perform(post("/statements/generate").param("month", "2026-10").with(client(1)).header("X-User-Role", "CONSEILLER"))
                .andExpect(status().isForbidden());
        mvc.perform(post("/statements/generate").param("month", YearMonth.now().plusMonths(1).toString()).with(role("CONSEILLER")))
                .andExpect(status().isBadRequest());
    }

    private static RequestPostProcessor client(long customerId) {
        return jwt().jwt(t -> t.claim("customer_id", customerId)).authorities(new SimpleGrantedAuthority("ROLE_CLIENT"));
    }

    private static RequestPostProcessor role(String role) {
        return jwt().authorities(new SimpleGrantedAuthority("ROLE_" + role));
    }
}
