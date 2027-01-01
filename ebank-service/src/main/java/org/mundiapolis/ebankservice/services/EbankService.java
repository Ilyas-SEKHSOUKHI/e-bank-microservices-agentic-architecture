package org.mundiapolis.ebankservice.services;

import org.mundiapolis.ebankservice.dto.AccountMonthlyActivity;
import org.mundiapolis.ebankservice.entities.AccountOperation;
import org.mundiapolis.ebankservice.entities.BankAccount;
import org.mundiapolis.ebankservice.entities.OperationType;
import org.mundiapolis.ebankservice.feign.CustomerRestClient;
import org.mundiapolis.ebankservice.model.Customer;
import org.mundiapolis.ebankservice.repository.AccountOperationRepository;
import org.mundiapolis.ebankservice.repository.BankAccountRepository;
import org.springframework.ai.mcp.annotation.McpTool;
import org.springframework.ai.mcp.annotation.McpToolParam;
import org.mundiapolis.ebankservice.events.OperationSaved;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.ZoneId;
import java.time.format.DateTimeParseException;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class EbankService {
    private final BankAccountRepository accountRepository;
    private final AccountOperationRepository operationRepository;
    private final CustomerRestClient customerRestClient;
    private final ApplicationEventPublisher events;
    private final ZoneId zone;

    public EbankService(BankAccountRepository accountRepository,
                        AccountOperationRepository operationRepository,
                        CustomerRestClient customerRestClient,
                        ApplicationEventPublisher events,
                        ZoneId zone) {
        this.accountRepository = accountRepository;
        this.operationRepository = operationRepository;
        this.customerRestClient = customerRestClient;
        this.events = events;
        this.zone = zone;
    }

    @McpTool(description = "Get all bank accounts")
    public List<BankAccount> getAllBankAccounts() {
        return accountRepository.findAll();
    }

    @McpTool(description = "Get all bank accounts belonging to a specific customer id")
    public List<BankAccount> getAccountsByCustomerId(
            @McpToolParam(description = "The customer id") Long customerId) {
        return accountRepository.findByCustomerId(customerId);
    }

    @McpTool(description = "Get a bank account by its id including customer details")
    public BankAccount getBankAccountById(
            @McpToolParam(description = "The bank account id") String id) {
        BankAccount bankAccount = accountRepository.findById(id)
                .orElseThrow(() -> new NoSuchElementException("Account not found: " + id));
        bankAccount.setCustomer(
                customerRestClient.getCustomerById(bankAccount.getCustomerId()));
        return bankAccount;
    }

    @McpTool(description = "Save a new bank account")
    public BankAccount save(
            @McpToolParam(description = "The bank account to save (balance, type, customerId)") BankAccount bankAccount) {
        try {
            Customer customer = customerRestClient.getCustomerById(bankAccount.getCustomerId());
            if (customer == null) {
                throw new IllegalArgumentException("Customer not found: " + bankAccount.getCustomerId());
            }
            bankAccount.setId(UUID.randomUUID().toString());
            bankAccount.setCreateAt(new Date());
            bankAccount.setBalance(round2(bankAccount.getBalance()));
            return accountRepository.save(bankAccount);
        } catch (Exception e) {
            throw new RuntimeException(e.getMessage(), e);
        }
    }

    @McpTool(description = "Get the operations history for a bank account")
    public List<AccountOperation> getAccountOperations(
            @McpToolParam(description = "The bank account id") String accountId) {
        if (!accountRepository.existsById(accountId)) {
            throw new NoSuchElementException("Account not found: " + accountId);
        }
        return operationRepository.findByAccountIdOrderByOperationDateDesc(accountId);
    }

    public List<AccountOperation> getAccountOperationsByMonth(String accountId, String yearMonth) {
        if (!accountRepository.existsById(accountId)) {
            throw new NoSuchElementException("Account not found: " + accountId);
        }
        YearMonth ym = parseYearMonth(yearMonth);
        LocalDateTime start = ym.atDay(1).atStartOfDay();
        LocalDateTime endExclusive = ym.plusMonths(1).atDay(1).atStartOfDay();
        return operationRepository.findByAccountIdAndOperationDateGreaterThanEqualAndOperationDateLessThanOrderByOperationDateAsc(
                accountId, start, endExclusive);
    }

    public List<AccountOperation> getOperationsByMonth(String yearMonth) {
        YearMonth ym = parseYearMonth(yearMonth);
        LocalDateTime start = ym.atDay(1).atStartOfDay();
        LocalDateTime endExclusive = ym.plusMonths(1).atDay(1).atStartOfDay();
        return operationRepository.findByOperationDateGreaterThanEqualAndOperationDateLessThanOrderByOperationDateAsc(
                start, endExclusive);
    }

    @Transactional
    public AccountOperation recordOperation(String accountId,
                                            OperationType type,
                                            double amount,
                                            String description,
                                            LocalDateTime operationDate) {
        return recordOperation(accountId, type, amount, description, operationDate, UUID.randomUUID().toString());
    }

    /** L'eventId n'est fourni que par le jeu de donnees de demonstration. */
    @Transactional
    public AccountOperation recordOperation(String accountId,
                                            OperationType type,
                                            double amount,
                                            String description,
                                            LocalDateTime operationDate,
                                            String eventId) {
        if (type == null) {
            throw new IllegalArgumentException("Operation type is required (DEBIT or CREDIT)");
        }
        if (amount <= 0) {
            throw new IllegalArgumentException("Operation amount must be strictly positive");
        }
        BankAccount account = accountRepository.findByIdForUpdate(accountId)
                .orElseThrow(() -> new NoSuchElementException("Account not found: " + accountId));

        double cleanAmount = round2(amount);
        if (type == OperationType.DEBIT && account.getBalance() < cleanAmount) {
            throw new IllegalArgumentException("Solde insuffisant pour le débit demandé");
        }

        double updatedBalance = type == OperationType.CREDIT
                ? round2(account.getBalance() + cleanAmount)
                : round2(account.getBalance() - cleanAmount);
        account.setBalance(updatedBalance);
        accountRepository.save(account);

        AccountOperation operation = AccountOperation.builder()
                .accountId(accountId)
                .type(type)
                .amount(cleanAmount)
                .description(description != null && !description.isBlank()
                        ? description.trim()
                        : (type == OperationType.CREDIT ? "Versement" : "Retrait"))
                .operationDate(operationDate != null ? operationDate : LocalDateTime.now(zone))
                .eventId(eventId)
                .build();

        AccountOperation saved = operationRepository.save(operation);
        events.publishEvent(new OperationSaved()); // publication Kafka apres le commit, voir OperationPublisher
        return saved;
    }

    public List<AccountMonthlyActivity> getMonthlyActivities(String yearMonth) {
        YearMonth ym = parseYearMonth(yearMonth);
        LocalDateTime start = ym.atDay(1).atStartOfDay();
        LocalDateTime endExclusive = ym.plusMonths(1).atDay(1).atStartOfDay();

        List<AccountOperation> monthOperations = operationRepository
                .findByOperationDateGreaterThanEqualAndOperationDateLessThanOrderByOperationDateAsc(start, endExclusive);

        Map<String, List<AccountOperation>> opsByAccount = monthOperations.stream()
                .collect(Collectors.groupingBy(
                        AccountOperation::getAccountId,
                        LinkedHashMap::new,
                        Collectors.toList()));

        List<AccountMonthlyActivity> activities = new ArrayList<>();
        for (Map.Entry<String, List<AccountOperation>> entry : opsByAccount.entrySet()) {
            String accountId = entry.getKey();
            Optional<BankAccount> optAccount = accountRepository.findById(accountId);
            if (optAccount.isEmpty()) {
                continue;
            }
            BankAccount account = optAccount.get();
            List<AccountOperation> afterOps = operationRepository
                    .findByAccountIdAndOperationDateGreaterThanEqualOrderByOperationDateAsc(accountId, endExclusive);
            double netChangeAfter = round2(afterOps.stream()
                    .mapToDouble(op -> op.getType() == OperationType.CREDIT ? op.getAmount() : -op.getAmount())
                    .sum());

            activities.add(new AccountMonthlyActivity(
                    account.getId(),
                    account.getCustomerId(),
                    account.getType(),
                    ym.toString(),
                    round2(account.getBalance()),
                    netChangeAfter,
                    entry.getValue()
            ));
        }
        return activities;
    }

    private YearMonth parseYearMonth(String yearMonth) {
        if (yearMonth == null || yearMonth.isBlank()) {
            return YearMonth.now(zone);
        }
        try {
            return YearMonth.parse(yearMonth.trim());
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException("Invalid month format (expected YYYY-MM): " + yearMonth);
        }
    }

    private double round2(double value) {
        return Math.round(value * 100.0) / 100.0;
    }

    /** Utilise par @PreAuthorize : le compte appartient-il au client du JWT ? */
    public boolean isOwner(String accountId, Authentication authentication) {
        return authentication.getPrincipal() instanceof Jwt jwt
                && jwt.getClaim("customer_id") instanceof Number customerId
                && accountRepository.findById(accountId)
                        .filter(a -> a.getCustomerId() == customerId.longValue()).isPresent();
    }
}
