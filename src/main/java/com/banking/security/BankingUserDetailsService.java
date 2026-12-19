package com.banking.security;

import com.banking.repository.BankUserRepository;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

@Service
public class BankingUserDetailsService implements UserDetailsService {

    private final BankUserRepository bankUserRepository;

    public BankingUserDetailsService(BankUserRepository bankUserRepository) {
        this.bankUserRepository = bankUserRepository;
    }

    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        return bankUserRepository.findByUsername(username)
                .map(BankingUserDetails::new)
                .orElseThrow(() -> new UsernameNotFoundException("User not found"));
    }
}
