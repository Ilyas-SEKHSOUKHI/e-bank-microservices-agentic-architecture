package org.mundiapolis.relevesservice.feign;

import org.mundiapolis.relevesservice.dto.AccountMonthlyActivityDto;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;

@FeignClient(name = "ebank-service")
public interface EbankRestClient {
    @GetMapping("/accounts/monthly-activity")
    List<AccountMonthlyActivityDto> getMonthlyActivities(@RequestParam("month") String month);
}
