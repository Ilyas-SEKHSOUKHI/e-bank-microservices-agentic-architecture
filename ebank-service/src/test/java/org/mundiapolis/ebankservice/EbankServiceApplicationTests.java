package org.mundiapolis.ebankservice;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(properties = {
        "spring.cloud.discovery.enabled=false",
        "eureka.client.enabled=false"
})
class EbankServiceApplicationTests {

    @Test
    void contextLoads() {
    }

}
