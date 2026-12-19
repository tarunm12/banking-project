package com.example.banking.account.dto;

import jakarta.validation.constraints.NotBlank;

public record CreateAccountRequest(@NotBlank String ownerName) {
}
