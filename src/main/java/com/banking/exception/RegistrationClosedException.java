package com.banking.exception;

public class RegistrationClosedException extends RuntimeException {

    public RegistrationClosedException() {
        super("Registration is closed because the single user is already registered");
    }
}
