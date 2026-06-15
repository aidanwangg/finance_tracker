package com.example.demo.service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import org.springframework.stereotype.Service;

import com.example.demo.dto.SummaryResponse;
import com.example.demo.dto.TransactionRequest;
import com.example.demo.exception.TransactionNotFoundException;
import com.example.demo.model.Category;
import com.example.demo.model.Transaction;
import com.example.demo.repository.TransactionRepository;

/**
 * Business logic for transactions: persistence orchestration plus the
 * income/expense aggregation behind {@code GET /summary}.
 */
@Service
public class TransactionService {

    private final TransactionRepository repository;

    public TransactionService(TransactionRepository repository) {
        this.repository = repository;
    }

    /**
     * Returns all transactions, optionally filtered by category.
     *
     * @param category category to filter by, or {@code null} for all
     */
    public List<Transaction> findAll(Category category) {
        return category == null
                ? repository.findAll()
                : repository.findByCategory(category);
    }

    /**
     * Returns the transaction with the given id.
     *
     * @throws TransactionNotFoundException if no such transaction exists
     */
    public Transaction findById(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new TransactionNotFoundException(id));
    }

    public Transaction create(TransactionRequest request) {
        LocalDate date = request.date() == null ? LocalDate.now() : request.date();
        Transaction transaction = new Transaction(
                request.description(),
                request.amount(),
                request.category(),
                date);
        return repository.save(transaction);
    }

    /**
     * Replaces the mutable fields of an existing transaction. As with
     * {@link #create}, an omitted date defaults to today.
     *
     * @throws TransactionNotFoundException if no such transaction exists
     */
    public Transaction update(Long id, TransactionRequest request) {
        Transaction transaction = findById(id);
        LocalDate date = request.date() == null ? LocalDate.now() : request.date();
        transaction.setDescription(request.description());
        transaction.setAmount(request.amount());
        transaction.setCategory(request.category());
        transaction.setDate(date);
        return repository.save(transaction);
    }

    public void delete(Long id) {
        if (!repository.existsById(id)) {
            throw new TransactionNotFoundException(id);
        }
        repository.deleteById(id);
    }

    /**
     * Aggregates every transaction into income, expense, and net totals.
     * Income is the sum of positive amounts; expenses are reported as a
     * positive figure; net is income minus expenses.
     */
    public SummaryResponse summarize() {
        BigDecimal totalIncome = BigDecimal.ZERO;
        BigDecimal totalExpenses = BigDecimal.ZERO;

        for (Transaction transaction : repository.findAll()) {
            BigDecimal amount = transaction.getAmount();
            if (amount.signum() >= 0) {
                totalIncome = totalIncome.add(amount);
            } else {
                totalExpenses = totalExpenses.add(amount.negate());
            }
        }

        BigDecimal netBalance = totalIncome.subtract(totalExpenses);
        return new SummaryResponse(totalIncome, totalExpenses, netBalance);
    }
}
