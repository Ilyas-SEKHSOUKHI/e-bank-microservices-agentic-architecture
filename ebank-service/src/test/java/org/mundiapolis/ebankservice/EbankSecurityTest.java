package org.mundiapolis.ebankservice;

import org.mundiapolis.ebankservice.repository.BankAccountRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = {
        "spring.cloud.discovery.enabled=false",
        "eureka.client.enabled=false"
})
@AutoConfigureMockMvc
class EbankSecurityTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private BankAccountRepository accounts;

    @Test
    void clientSeesOnlyTheirOwnAccounts() throws Exception {
        String account = accounts.findByCustomerId(1L).get(0).getId();
        mvc.perform(get("/accounts/customer/1").with(client(1))).andExpect(status().isOk());
        mvc.perform(get("/accounts/customer/1").with(client(2))).andExpect(status().isForbidden());
        mvc.perform(get("/accounts/" + account + "/operations").with(client(1))).andExpect(status().isOk())
                .andExpect(jsonPath("$[0].eventId").doesNotExist());
        mvc.perform(get("/accounts/" + account + "/operations").with(client(2))).andExpect(status().isForbidden());
        mvc.perform(get("/accounts/" + account).with(client(2))).andExpect(status().isForbidden());
        mvc.perform(get("/accounts").with(client(1))).andExpect(status().isForbidden());
        mvc.perform(get("/accounts")).andExpect(status().isUnauthorized());
    }

    @Test
    void operationsAreLimitedToTheOwnerOrAnAdvisorAndMonthlyActivityToTrustedCallers() throws Exception {
        String account = accounts.findByCustomerId(1L).get(0).getId();
        String body = "{\"type\":\"CREDIT\",\"amount\":10,\"description\":\"Test\"}";
        mvc.perform(post("/accounts/" + account + "/operations").with(client(2))
                .contentType(MediaType.APPLICATION_JSON).content(body)).andExpect(status().isForbidden());
        mvc.perform(post("/accounts/" + account + "/operations").with(client(1)).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"type\":\"CREDIT\",\"amount\":10,\"operationDate\":\"2020-01-01T10:00:00\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.operationDate").value(org.hamcrest.Matchers.not(org.hamcrest.Matchers.startsWith("2020"))));
        mvc.perform(post("/accounts/" + account + "/operations").with(role("CONSEILLER"))
                .contentType(MediaType.APPLICATION_JSON).content(body)).andExpect(status().isCreated());
        mvc.perform(get("/accounts/monthly-activity").with(client(1))).andExpect(status().isForbidden());
        mvc.perform(get("/accounts/monthly-activity").with(role("SERVICE"))).andExpect(status().isOk());
        mvc.perform(post("/mcp").with(role("CONSEILLER"))).andExpect(status().isForbidden());
    }

    private static RequestPostProcessor client(long customerId) {
        return jwt().jwt(t -> t.claim("customer_id", customerId)).authorities(new SimpleGrantedAuthority("ROLE_CLIENT"));
    }

    private static RequestPostProcessor role(String role) {
        return jwt().authorities(new SimpleGrantedAuthority("ROLE_" + role));
    }
}
