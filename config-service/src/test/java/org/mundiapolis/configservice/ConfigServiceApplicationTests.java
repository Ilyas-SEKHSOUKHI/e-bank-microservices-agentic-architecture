package org.mundiapolis.configservice;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class ConfigServiceApplicationTests {

    @Autowired
    private MockMvc mvc;

    @Test
    void sertLaConfigurationCommuneEtCelleDuService() throws Exception {
        mvc.perform(get("/credit-service/default"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("credit.min-amount")))
                .andExpect(content().string(containsString("ebank.zone")));
    }

}
