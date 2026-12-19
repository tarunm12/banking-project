package com.banking.repository;

import com.banking.entity.BankUser;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface BankUserRepository extends JpaRepository<BankUser, UUID> {

    Optional<BankUser> findByUsername(String username);

    boolean existsByRegistrationSlot(String registrationSlot);
}
