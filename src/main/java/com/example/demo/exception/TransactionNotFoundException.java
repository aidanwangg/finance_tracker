package com.example.demo.exception;

/** Thrown when a transaction lookup by id finds nothing. */
public class TransactionNotFoundException extends RuntimeException {

    public TransactionNotFoundException(Long id) {
        super("Transaction not found: " + id);
    }
}
