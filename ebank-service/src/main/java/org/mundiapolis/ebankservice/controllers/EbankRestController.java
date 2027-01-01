package org.mundiapolis.ebankservice.controllers;

import org.mundiapolis.ebankservice.dto.AccountMonthlyActivity;
import org.mundiapolis.ebankservice.dto.OperationRequest;
import org.mundiapolis.ebankservice.entities.AccountOperation;
import org.mundiapolis.ebankservice.entities.BankAccount;
import org.mundiapolis.ebankservice.services.EbankService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;

@RestController
public class EbankRestController {
    private final EbankService ebankService;

    public EbankRestController(EbankService ebankService) {
        this.ebankService = ebankService;
    }

    @GetMapping("/accounts")
    public List<BankAccount> getAllBankAccounts() {
        return ebankService.getAllBankAccounts();
    }

    @GetMapping("/accounts/customer/{customerId}")
    public List<BankAccount> getAccountsByCustomer(@PathVariable Long customerId) {
        return ebankService.getAccountsByCustomerId(customerId);
    }

    @GetMapping("/accounts/{id}")
    public BankAccount getBankAccountById(@PathVariable String id) {
        return ebankService.getBankAccountById(id);
    }

    @PostMapping("/accounts")
    public BankAccount save(@RequestBody BankAccount bankAccount) {
        return ebankService.save(bankAccount);
    }

    @GetMapping("/accounts/{id}/operations")
    public List<AccountOperation> getAccountOperations(
            @PathVariable String id,
            @RequestParam(name = "month", required = false) String month) {
        if (month != null && !month.isBlank()) {
            return ebankService.getAccountOperationsByMonth(id, month);
        }
        return ebankService.getAccountOperations(id);
    }

    @PostMapping("/accounts/{id}/operations")
    @ResponseStatus(HttpStatus.CREATED)
    public AccountOperation recordOperation(
            @PathVariable String id,
            @RequestBody OperationRequest request) {
        return ebankService.recordOperation(
                id,
                request.type(),
                request.amount(),
                request.description(),
                request.operationDate());
    }

    @GetMapping("/operations")
    public List<AccountOperation> getOperationsByMonth(
            @RequestParam(name = "month", required = false) String month) {
        return ebankService.getOperationsByMonth(month);
    }

    @GetMapping("/accounts/monthly-activity")
    public List<AccountMonthlyActivity> getMonthlyActivities(
            @RequestParam(name = "month", required = false) String month) {
        return ebankService.getMonthlyActivities(month);
    }

    @ExceptionHandler(NoSuchElementException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public Map<String, String> handleNotFound(NoSuchElementException e) {
        return Map.of("error", e.getMessage());
    }

    @ExceptionHandler(IllegalArgumentException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public Map<String, String> handleBadRequest(IllegalArgumentException e) {
        return Map.of("error", e.getMessage());
    }
}
