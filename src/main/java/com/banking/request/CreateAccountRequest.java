package com.banking.request;

import jakarta.validation.constraints.NotBlank;

public record CreateAccountRequest(@NotBlank String ownerName) {
}
