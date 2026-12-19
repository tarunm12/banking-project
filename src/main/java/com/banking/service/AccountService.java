package com.banking.service;

import com.banking.entity.Account;
import com.banking.entity.BankUser;
import com.banking.entity.Transaction;
import com.banking.entity.TransactionType;
import com.banking.exception.AccountNotFoundException;
import com.banking.exception.InsufficientFundsException;
import com.banking.exception.InvalidTransferException;
import com.banking.repository.AccountRepository;
import com.banking.repository.BankUserRepository;
import com.banking.repository.TransactionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

@Service
public class AccountService {

    private final AccountRepository accountRepository;
    private final TransactionRepository transactionRepository;
    private final BankUserRepository bankUserRepository;

    public AccountService(
            AccountRepository accountRepository,
            TransactionRepository transactionRepository,
            BankUserRepository bankUserRepository) {
        this.accountRepository = accountRepository;
        this.transactionRepository = transactionRepository;
        this.bankUserRepository = bankUserRepository;
    }

    @Transactional
    public Account createAccount(String ownerName, UUID ownerId) {
        BankUser owner = bankUserRepository.getReferenceById(ownerId);
        return accountRepository.save(new Account(ownerName, owner));
    }

    @Transactional(readOnly = true)
    public List<Account> getAccounts(UUID ownerId) {
        return accountRepository.findAllByOwnerIdOrderById(ownerId);
    }

    @Transactional(readOnly = true)
    public Account getAccount(UUID accountId, UUID ownerId) {
        return findAccount(accountId, ownerId);
    }

    @Transactional
    public Account deposit(UUID accountId, UUID ownerId, BigDecimal amount) {
        Account account = findAccount(accountId, ownerId);
        account.deposit(amount);
        accountRepository.save(account);
        transactionRepository.save(new Transaction(TransactionType.DEPOSIT, amount, null, accountId));
        return account;
    }

    @Transactional
    public Account withdraw(UUID accountId, UUID ownerId, BigDecimal amount) {
        Account account = findAccount(accountId, ownerId);
        account.withdraw(amount);
        accountRepository.save(account);
        transactionRepository.save(new Transaction(TransactionType.WITHDRAWAL, amount, accountId, null));
        return account;
    }

    @Transactional
    public Account transfer(UUID sourceAccountId, UUID targetAccountId, UUID ownerId, BigDecimal amount) {
        return executeTransfer(sourceAccountId, targetAccountId, ownerId, amount, TransactionType.TRANSFER)
                .sourceAccount();
    }

    @Transactional
    public Transaction transferForPayment(
            UUID sourceAccountId,
            UUID targetAccountId,
            UUID ownerId,
            BigDecimal amount,
            TransactionType type) {
        return executeTransfer(sourceAccountId, targetAccountId, ownerId, amount, type).transaction();
    }

    @Transactional
    public Transaction makeExternalPayment(
            UUID sourceAccountId,
            UUID ownerId,
            BigDecimal amount,
            TransactionType type,
            String recipient) {
        Account source = findAccount(sourceAccountId, ownerId);
        source.withdraw(amount);
        accountRepository.save(source);
        return transactionRepository.save(new Transaction(type, amount, sourceAccountId, null, recipient));
    }

    private TransferResult executeTransfer(
            UUID sourceAccountId,
            UUID targetAccountId,
            UUID ownerId,
            BigDecimal amount,
            TransactionType type) {
        if (sourceAccountId.equals(targetAccountId)) {
            throw new InvalidTransferException("Source and target accounts must be different");
        }

        Account source = findAccount(sourceAccountId, ownerId);
        Account target = findAccount(targetAccountId, ownerId);
        source.withdraw(amount);
        target.deposit(amount);
        accountRepository.save(source);
        accountRepository.save(target);
        Transaction transaction = transactionRepository.save(new Transaction(
                type, amount, sourceAccountId, targetAccountId));
        return new TransferResult(source, transaction);
    }

    @Transactional(readOnly = true)
    public List<Transaction> getTransactions(UUID accountId, UUID ownerId) {
        findAccount(accountId, ownerId);
        return transactionRepository.findBySourceAccountIdOrTargetAccountIdOrderByCreatedAtDesc(
                accountId, accountId);
    }

    private Account findAccount(UUID accountId, UUID ownerId) {
        return accountRepository.findByIdAndOwnerId(accountId, ownerId)
                .orElseThrow(() -> new AccountNotFoundException(accountId));
    }

    private record TransferResult(Account sourceAccount, Transaction transaction) {
    }
}
