package com.therapy.earsforyou.exceptions;

public class AccountPendingRecoveryException extends RuntimeException {
    public AccountPendingRecoveryException(String message) {
        super(message);
    }
}
