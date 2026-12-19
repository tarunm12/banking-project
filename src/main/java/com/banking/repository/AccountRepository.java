package com.banking.repository;

import com.banking.entity.Account;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;
import java.util.List;
import java.util.Optional;

public interface AccountRepository extends JpaRepository<Account, UUID> {

    Optional<Account> findByIdAndOwnerId(UUID id, UUID ownerId);

    List<Account> findAllByOwnerIdOrderById(UUID ownerId);

    List<Account> findAllByOwnerIsNull();
}
