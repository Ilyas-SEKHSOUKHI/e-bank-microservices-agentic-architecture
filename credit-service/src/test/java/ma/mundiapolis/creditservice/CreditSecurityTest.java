package ma.mundiapolis.creditservice;

import ma.mundiapolis.creditservice.entities.CreditChannel;
import ma.mundiapolis.creditservice.service.CreditService;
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
import static org.junit.jupiter.api.Assertions.assertEquals;

/** Les droits viennent du JWT verifie, jamais des en-tetes ou du corps envoyes par l'appelant. */
@SpringBootTest(properties = {
        "spring.cloud.discovery.enabled=false",
        "eureka.client.enabled=false"
})
@AutoConfigureMockMvc
class CreditSecurityTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private CreditService creditService;

    @Test
    void unauthenticatedCallsAreRejected() throws Exception {
        mvc.perform(get("/credits").header("X-User-Role", "CONSEILLER")).andExpect(status().isUnauthorized());
        mvc.perform(post("/credits").contentType(MediaType.APPLICATION_JSON).content("{\"customerId\":1,\"amount\":1000,\"duration\":12}"))
                .andExpect(status().isUnauthorized());
        mvc.perform(post("/mcp")).andExpect(status().isUnauthorized());
    }

    @Test
    void forgedIdentityHeadersAreIgnored() throws Exception {
        Long id = creditService.submitCreditRequest(1L, 20000, 24, null, CreditChannel.ANGULAR).getId();
        mvc.perform(get("/credits/" + id).with(client(1))).andExpect(status().isOk());
        mvc.perform(get("/credits/" + id).with(client(2)).header("X-Customer-Id", "1")).andExpect(status().isForbidden());
        mvc.perform(get("/credits/customer/1").with(client(2)).header("x-customer-id", "1").header("x-user-role", "CONSEILLER"))
                .andExpect(status().isForbidden());
        mvc.perform(get("/credits").with(client(2)).header("X-User-Role", "CONSEILLER")).andExpect(status().isForbidden());
        mvc.perform(patch("/credits/" + id + "/decision").with(client(1)).header("X-User-Role", "CONSEILLER")
                .contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"ACCEPTEE\"}")).andExpect(status().isForbidden());
    }

    @Test
    void clientSubmitsOnlyForThemselvesAndOnTheAngularChannel() throws Exception {
        mvc.perform(post("/credits").with(client(2)).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"amount\":15000,\"duration\":12,\"channel\":\"TELEGRAM\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.customerId").value(2))
                .andExpect(jsonPath("$.channel").value("ANGULAR"))
                .andExpect(jsonPath("$.status").value("EN_ATTENTE"));
        mvc.perform(post("/credits").with(client(2)).contentType(MediaType.APPLICATION_JSON)
                .content("{\"customerId\":1,\"amount\":15000,\"duration\":12}")).andExpect(status().isForbidden());
    }

    @Test
    void technicalRolesOnlyReachTheirOwnEndpoints() throws Exception {
        mvc.perform(get("/credits/customer/1").with(role("BOT"))).andExpect(status().isForbidden());
        mvc.perform(get("/telegram-links/chat/42").with(role("BOT"))).andExpect(status().isOk());
        mvc.perform(get("/telegram-links/chat/42").with(client(1))).andExpect(status().isForbidden());
        mvc.perform(post("/mcp").with(client(1))).andExpect(status().isForbidden());
        mvc.perform(get("/credits/stats").with(role("CONSEILLER"))).andExpect(status().isOk());
    }

    @Test
    void replayedConfirmationReturnsTheSameRequest() {
        int before = creditService.getCreditsByCustomerId(3L).size();
        var first = creditService.submitCreditRequest(3L, 9000, 12, null, CreditChannel.TELEGRAM, "recap-1");
        var replay = creditService.submitCreditRequest(3L, 9000, 12, null, CreditChannel.TELEGRAM, "recap-1");
        assertEquals(first.getReference(), replay.getReference());
        assertEquals(before + 1, creditService.getCreditsByCustomerId(3L).size());
    }

    private static RequestPostProcessor client(long customerId) {
        return jwt().jwt(t -> t.claim("customer_id", customerId)).authorities(new SimpleGrantedAuthority("ROLE_CLIENT"));
    }

    private static RequestPostProcessor role(String role) {
        return jwt().authorities(new SimpleGrantedAuthority("ROLE_" + role));
    }
}
