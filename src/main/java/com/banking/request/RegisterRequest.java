package com.banking.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record RegisterRequest(
        @NotBlank
        @Size(min = 3, max = 32)
        @Pattern(regexp = "^[a-zA-Z0-9._-]+$", message = "Username contains unsupported characters")
        String username,
        @NotBlank
        @Size(min = 12, max = 72, message = "Password must be between 12 and 72 characters")
        String password) {
}
