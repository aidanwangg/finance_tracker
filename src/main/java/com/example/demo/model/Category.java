package com.example.demo.model;

/**
 * High-level buckets a {@link Transaction} can fall into.
 * INCOME is intended for positive amounts; the rest are typical expense categories.
 */
public enum Category {
    INCOME,
    FOOD,
    HOUSING,
    TRANSPORT,
    UTILITIES,
    ENTERTAINMENT,
    HEALTH,
    OTHER
}
