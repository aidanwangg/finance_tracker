package com.example.demo.dto;

import java.math.BigDecimal;

/**
 * Aggregated view returned by {@code GET /summary}.
 *
 * <ul>
 *   <li>{@code totalIncome} – sum of all positive amounts</li>
 *   <li>{@code totalExpenses} – sum of all negative amounts, reported as a positive figure</li>
 *   <li>{@code netBalance} – income minus expenses (i.e. the sum of every amount)</li>
 * </ul>
 */
public record SummaryResponse(
        BigDecimal totalIncome,
        BigDecimal totalExpenses,
        BigDecimal netBalance
) {
}
