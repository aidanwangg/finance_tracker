package com.example.demo.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

import com.example.demo.model.Category;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

/**
 * Inbound payload for creating a transaction.
 *
 * <p>{@code amount} is signed (negative = expense, positive = income), so it is
 * validated as non-null rather than positive. {@code date} defaults to today
 * when omitted (handled in the service layer).
 */
public record TransactionRequest(

        @NotBlank(message = "description must not be blank")
        String description,

        @NotNull(message = "amount is required")
        BigDecimal amount,

        @NotNull(message = "category is required")
        Category category,

        LocalDate date
) {
}
