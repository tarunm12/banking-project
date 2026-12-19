package com.banking;

import com.banking.entity.Account;
import com.banking.entity.Transaction;
import com.banking.entity.TransactionType;
import com.banking.exception.AccountNotFoundException;
import com.banking.exception.InsufficientFundsException;
import com.banking.exception.InvalidTransferException;
import com.banking.repository.AccountRepository;
import com.banking.repository.TransactionRepository;
import com.banking.service.AccountService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AccountServiceTest {

    @Mock
    private AccountRepository accountRepository;

    @Mock
    private TransactionRepository transactionRepository;

    private AccountService accountService;

    @BeforeEach
    void setUp() {
        accountService = new AccountService(accountRepository, transactionRepository);
    }

    @Test
    void depositUpdatesBalanceAndRecordsTransaction() {
        UUID accountId = UUID.randomUUID();
        Account account = account("100.00");
        when(accountRepository.findById(accountId)).thenReturn(Optional.of(account));

        Account result = accountService.deposit(accountId, new BigDecimal("25.50"));

        assertEquals(new BigDecimal("125.50"), result.getBalance());
        ArgumentCaptor<Transaction> captor = ArgumentCaptor.forClass(Transaction.class);
        verify(transactionRepository).save(captor.capture());
        assertEquals(TransactionType.DEPOSIT, captor.getValue().getType());
        assertEquals(accountId, captor.getValue().getTargetAccountId());
    }

    @Test
    void withdrawalRejectsAmountsAboveBalanceWithoutRecordingTransaction() {
        UUID accountId = UUID.randomUUID();
        Account account = account("10.00");
        when(accountRepository.findById(accountId)).thenReturn(Optional.of(account));

        assertThrows(InsufficientFundsException.class,
                () -> accountService.withdraw(accountId, new BigDecimal("10.01")));

        assertEquals(new BigDecimal("10.00"), account.getBalance());
        org.mockito.Mockito.verifyNoInteractions(transactionRepository);
    }

    @Test
    void transferMovesMoneyAndRecordsBothAccounts() {
        UUID sourceId = UUID.randomUUID();
        UUID targetId = UUID.randomUUID();
        Account source = account("80.00");
        Account target = account("20.00");
        when(accountRepository.findById(sourceId)).thenReturn(Optional.of(source));
        when(accountRepository.findById(targetId)).thenReturn(Optional.of(target));
        when(accountRepository.save(any(Account.class))).thenAnswer(invocation -> invocation.getArgument(0));

        accountService.transfer(sourceId, targetId, new BigDecimal("30.00"));

        assertEquals(new BigDecimal("50.00"), source.getBalance());
        assertEquals(new BigDecimal("50.00"), target.getBalance());
        ArgumentCaptor<Transaction> captor = ArgumentCaptor.forClass(Transaction.class);
        verify(transactionRepository).save(captor.capture());
        assertEquals(TransactionType.TRANSFER, captor.getValue().getType());
        assertEquals(sourceId, captor.getValue().getSourceAccountId());
        assertEquals(targetId, captor.getValue().getTargetAccountId());
    }

    @Test
    void transferToSameAccountIsRejectedBeforeLoadingAccounts() {
        UUID accountId = UUID.randomUUID();

        assertThrows(InvalidTransferException.class,
                () -> accountService.transfer(accountId, accountId, new BigDecimal("1.00")));

        org.mockito.Mockito.verifyNoInteractions(accountRepository, transactionRepository);
    }

    @Test
    void missingAccountIsReported() {
        UUID accountId = UUID.randomUUID();
        when(accountRepository.findById(accountId)).thenReturn(Optional.empty());

        assertThrows(AccountNotFoundException.class, () -> accountService.getAccount(accountId));
    }

    private Account account(String balance) {
        Account account = new Account("Test User");
        account.deposit(new BigDecimal(balance));
        return account;
    }
}
