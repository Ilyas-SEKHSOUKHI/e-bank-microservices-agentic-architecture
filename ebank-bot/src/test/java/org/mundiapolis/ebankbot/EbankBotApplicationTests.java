package org.mundiapolis.ebankbot;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(properties = {
        "spring.ai.google.genai.api-key=test-key",
        "spring.cloud.discovery.enabled=false",
        "eureka.client.enabled=false",
        "spring.ai.mcp.client.enabled=false",
        "telegram.bot.token="
})
class EbankBotApplicationTests {

    @Test
    void contextLoads() {
    }

}
