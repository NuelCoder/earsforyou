package com.therapy.earsforyou.exceptions;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.HashMap;
import java.util.Map;

@RestControllerAdvice
public class GlobalExceptionHandler {
    @ExceptionHandler(BadRequestException.class)
    public ResponseEntity<Map<String, Object>> handleBadRequest(BadRequestException ex) {
        Map<String, Object> errorMap = new HashMap<>();
        errorMap.put("Error", ex.getMessage());
        return new ResponseEntity<>(errorMap, HttpStatus.BAD_REQUEST);
    }

    @ExceptionHandler(BadInputException.class)
    public ResponseEntity<Map<String, Object>> handleBadInput(BadInputException ex) {
        Map<String, Object> errorMap = new HashMap<>();
        errorMap.put("Error", ex.getMessage());
        return new ResponseEntity<>(errorMap, HttpStatus.BAD_REQUEST);
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<Map<String, Object>> handleAccessDenied(AccessDeniedException ex) {
        Map<String, Object> errorMap = new HashMap<>();
        errorMap.put("Error", ex.getMessage());
        return new ResponseEntity<>(errorMap, HttpStatus.BAD_REQUEST);
    }

    @ExceptionHandler(AccountPendingRecoveryException.class)
    public ResponseEntity<Map<String, Object>> handleAccountPendingRecovery(AccountPendingRecoveryException ex) {
        Map<String, Object> errorMap = new HashMap<>();
        errorMap.put("error", "RECOVERY_PENDING");
        errorMap.put("message", ex.getMessage());
        return new ResponseEntity<>(errorMap, HttpStatus.BAD_REQUEST);
    }

    @ExceptionHandler(AccountPermanentlyDeletedException.class)
    public ResponseEntity<Map<String, Object>> handleAccountPermanentlyDeleted(AccountPermanentlyDeletedException ex) {
        Map<String, Object> errorMap = new HashMap<>();
        errorMap.put("error", "ACCOUNT_GONE");
        errorMap.put("message", ex.getMessage());
        return new ResponseEntity<>(errorMap, HttpStatus.BAD_REQUEST);
    }

    @ExceptionHandler(TooManyRequestException.class)
    public ResponseEntity<Map<String, Object>> handleTooManyRequests(TooManyRequestException ex) {
        Map<String, Object> errorMap = new HashMap<>();
        errorMap.put("error", "TOO_MANY_REQUESTS");
        errorMap.put("message", ex.getMessage());
        return new ResponseEntity<>(errorMap, HttpStatus.TOO_MANY_REQUESTS);
    }
}

