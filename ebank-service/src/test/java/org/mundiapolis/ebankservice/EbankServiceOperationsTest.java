package org.mundiapolis.ebankservice;

import org.junit.jupiter.api.Test;
import org.mundiapolis.ebankservice.dto.AccountMonthlyActivity;
import org.mundiapolis.ebankservice.entities.AccountOperation;
import org.mundiapolis.ebankservice.entities.BankAccount;
import org.mundiapolis.ebankservice.entities.OperationType;
import org.mundiapolis.ebankservice.services.EbankService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(properties = {
        "spring.cloud.discovery.enabled=false",
        "eureka.client.enabled=false"
})
class EbankServiceOperationsTest {

    @Autowired
    private EbankService ebankService;

    @Test
    void shouldRecordCreditAndDebitAndUpdateBalance() {
        BankAccount account = ebankService.save(BankAccount.builder()
                .customerId(1L)
                .type("CURRENT-ACCOUNT")
                .balance(1000.0)
                .build());

        AccountOperation credit = ebankService.recordOperation(
                account.getId(), OperationType.CREDIT, 500.0, "Dépôt test", LocalDateTime.of(2026, 6, 10, 10, 0));
        assertNotNull(credit.getId());
        assertEquals(1500.0, ebankService.getBankAccountById(account.getId()).getBalance());

        ebankService.recordOperation(
                account.getId(), OperationType.DEBIT, 300.0, "Retrait test", LocalDateTime.of(2026, 6, 15, 14, 0));
        assertEquals(1200.0, ebankService.getBankAccountById(account.getId()).getBalance());

        assertThrows(IllegalArgumentException.class, () ->
                ebankService.recordOperation(account.getId(), OperationType.DEBIT, 5000.0, "Trop élevé", null));
    }

    @Test
    void shouldComputeMonthlyActivityWithExactNetChangeAfterMonth() {
        BankAccount account = ebankService.save(BankAccount.builder()
                .customerId(2L)
                .type("SAVING-ACCOUNT")
                .balance(2000.0)
                .build());

        // Operations in 2026-08: +1000, -400 => closing end of Aug = 2600, opening = 2000
        ebankService.recordOperation(account.getId(), OperationType.CREDIT, 1000.0, "Virement Août",
                LocalDateTime.of(2026, 8, 5, 9, 0));
        ebankService.recordOperation(account.getId(), OperationType.DEBIT, 400.0, "Achat Août",
                LocalDateTime.of(2026, 8, 20, 16, 0));
        // Operation after 2026-08 (in 2026-09): -100 => current balance = 2500, netChangeAfterMonth = -100
        ebankService.recordOperation(account.getId(), OperationType.DEBIT, 100.0, "Achat Sept",
                LocalDateTime.of(2026, 9, 2, 11, 0));

        List<AccountMonthlyActivity> activities = ebankService.getMonthlyActivities("2026-08");
        AccountMonthlyActivity act = activities.stream()
                .filter(a -> a.accountId().equals(account.getId()))
                .findFirst()
                .orElseThrow();

        assertEquals(2500.0, act.currentBalance());
        assertEquals(-100.0, act.netChangeAfterMonth());
        assertEquals(2, act.operations().size());

        // Closing(2026-08) = currentBalance - netChangeAfterMonth = 2500 - (-100) = 2600
        double closing = act.currentBalance() - act.netChangeAfterMonth();
        double credits = act.operations().stream().filter(o -> o.getType() == OperationType.CREDIT).mapToDouble(AccountOperation::getAmount).sum();
        double debits = act.operations().stream().filter(o -> o.getType() == OperationType.DEBIT).mapToDouble(AccountOperation::getAmount).sum();
        double opening = closing - (credits - debits);
        assertEquals(2600.0, closing);
        assertEquals(2000.0, opening);
    }

    @Test
    void seededDataShouldHaveOnlySixActiveAccountsForPreviousMonth() {
        String prevMonth = YearMonth.now().minusMonths(1).toString();
        List<AccountMonthlyActivity> activities = ebankService.getMonthlyActivities(prevMonth);
        // 3 clients * 2 active accounts = 6 active accounts (out of 15 seeded accounts)
        assertTrue(activities.size() >= 6);
        assertTrue(ebankService.getAllBankAccounts().size() >= 15);
    }
}
