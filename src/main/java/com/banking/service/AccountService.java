package com.example.banking.account;

import com.example.banking.transaction.Transaction;
import com.example.banking.transaction.TransactionRepository;
import com.example.banking.transaction.TransactionType;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

@Service
public class AccountService {

    private final AccountRepository accountRepository;
    private final TransactionRepository transactionRepository;

    public AccountService(AccountRepository accountRepository, TransactionRepository transactionRepository) {
        this.accountRepository = accountRepository;
        this.transactionRepository = transactionRepository;
    }

    @Transactional
    public Account createAccount(String ownerName) {
        return accountRepository.save(new Account(ownerName));
    }

    @Transactional(readOnly = true)
    public Account getAccount(UUID accountId) {
        return findAccount(accountId);
    }

    @Transactional
    public Account deposit(UUID accountId, BigDecimal amount) {
        Account account = findAccount(accountId);
        account.deposit(amount);
        accountRepository.save(account);
        transactionRepository.save(new Transaction(TransactionType.DEPOSIT, amount, null, accountId));
        return account;
    }

    @Transactional
    public Account withdraw(UUID accountId, BigDecimal amount) {
        Account account = findAccount(accountId);
        account.withdraw(amount);
        accountRepository.save(account);
        transactionRepository.save(new Transaction(TransactionType.WITHDRAWAL, amount, accountId, null));
        return account;
    }

    @Transactional
    public Account transfer(UUID sourceAccountId, UUID targetAccountId, BigDecimal amount) {
        if (sourceAccountId.equals(targetAccountId)) {
            throw new InvalidTransferException("Source and target accounts must be different");
        }

        Account source = findAccount(sourceAccountId);
        Account target = findAccount(targetAccountId);
        source.withdraw(amount);
        target.deposit(amount);
        accountRepository.save(source);
        accountRepository.save(target);
        transactionRepository.save(new Transaction(
                TransactionType.TRANSFER, amount, sourceAccountId, targetAccountId));
        return source;
    }

    @Transactional(readOnly = true)
    public List<Transaction> getTransactions(UUID accountId) {
        findAccount(accountId);
        return transactionRepository.findBySourceAccountIdOrTargetAccountIdOrderByCreatedAtDesc(
                accountId, accountId);
    }

    private Account findAccount(UUID accountId) {
        return accountRepository.findById(accountId)
                .orElseThrow(() -> new AccountNotFoundException(accountId));
    }
}
