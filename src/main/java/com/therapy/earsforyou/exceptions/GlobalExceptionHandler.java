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
        errorMap.put("message", ex.getMessage()); // Changed from "Error" to "message"
        return new ResponseEntity<>(errorMap, HttpStatus.BAD_REQUEST);
    }

    @ExceptionHandler(BadInputException.class)
    public ResponseEntity<Map<String, Object>> handleBadInput(BadInputException ex) {
        Map<String, Object> errorMap = new HashMap<>();
        errorMap.put("message", ex.getMessage()); // Changed from "Error" to "message"
        return new ResponseEntity<>(errorMap, HttpStatus.BAD_REQUEST);
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<Map<String, Object>> handleAccessDenied(AccessDeniedException ex) {
        Map<String, Object> errorMap = new HashMap<>();
        errorMap.put("message", ex.getMessage()); // Changed from "Error" to "message"
        // Changed to FORBIDDEN (403) to match REST standards
        return new ResponseEntity<>(errorMap, HttpStatus.FORBIDDEN);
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

    // --- NEW: Handles "Wrong email or password" ---
    @ExceptionHandler(BadCredentialsException.class)
    public ResponseEntity<Map<String, Object>> handleBadCredentials(BadCredentialsException ex) {
        Map<String, Object> errorMap = new HashMap<>();
        errorMap.put("message", "Incorrect email or password.");
        return new ResponseEntity<>(errorMap, HttpStatus.UNAUTHORIZED); // 401
    }

    // --- NEW: Safety net for unexpected crashes ---
    @ExceptionHandler(Exception.class)
    public ResponseEntity<Map<String, Object>> handleGenericException(Exception ex) {
        Map<String, Object> errorMap = new HashMap<>();
        errorMap.put("message", "An unexpected server error occurred. Please try again later.");

        // Log the actual error to the console so you can debug it
        System.err.println("🚨 UNEXPECTED EXCEPTION: " + ex.getMessage());
        ex.printStackTrace();

        return new ResponseEntity<>(errorMap, HttpStatus.INTERNAL_SERVER_ERROR); // 500
    }
}

