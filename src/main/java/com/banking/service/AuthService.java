package com.banking.service;

import com.banking.entity.BankUser;
import com.banking.exception.RegistrationClosedException;
import com.banking.repository.AccountRepository;
import com.banking.repository.BankUserRepository;
import com.banking.request.RegisterRequest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;

@Service
public class AuthService {

    private static final String REGISTRATION_SLOT = "SINGLE_USER";

    private final BankUserRepository bankUserRepository;
    private final AccountRepository accountRepository;
    private final PasswordEncoder passwordEncoder;

    public AuthService(
            BankUserRepository bankUserRepository,
            AccountRepository accountRepository,
            PasswordEncoder passwordEncoder) {
        this.bankUserRepository = bankUserRepository;
        this.accountRepository = accountRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public BankUser register(RegisterRequest request) {
        if (bankUserRepository.existsByRegistrationSlot(REGISTRATION_SLOT)) {
            throw new RegistrationClosedException();
        }

        String normalizedUsername = request.username().toLowerCase(Locale.ROOT);
        try {
            BankUser user = bankUserRepository.saveAndFlush(
                    new BankUser(normalizedUsername, passwordEncoder.encode(request.password())));
            accountRepository.findAllByOwnerIsNull().forEach(account -> account.assignOwner(user));
            return user;
        } catch (DataIntegrityViolationException exception) {
            throw new RegistrationClosedException();
        }
    }
}
