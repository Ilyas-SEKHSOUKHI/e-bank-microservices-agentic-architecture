package ma.mundiapolis.creditservice.controllers;
import lombok.AllArgsConstructor;
import ma.mundiapolis.creditservice.entities.Credit;
import ma.mundiapolis.creditservice.service.CreditService;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@AllArgsConstructor
public class CreditRestController {

    private CreditService creditService;

    @GetMapping("/credits")
    public List<Credit> getAllCredits(){
        return creditService.getAllCredits();
    }

    @GetMapping("/credits/{id}")
    public Credit getCreditById(@PathVariable Long id){
        return creditService.getCreditById(id);
    }

    @PostMapping("/credits")
    public Credit save(@RequestBody Credit credit){
        return creditService.saveCredit(credit);
    }
}
