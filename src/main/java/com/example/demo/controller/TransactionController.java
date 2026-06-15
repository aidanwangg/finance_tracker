package com.example.demo.controller;

import java.net.URI;
import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.util.UriComponentsBuilder;

import com.example.demo.dto.SummaryResponse;
import com.example.demo.dto.TransactionRequest;
import com.example.demo.model.Category;
import com.example.demo.model.Transaction;
import com.example.demo.service.TransactionService;

import jakarta.validation.Valid;

/**
 * REST endpoints for managing transactions and viewing the financial summary.
 */
@RestController
public class TransactionController {

    private final TransactionService service;

    public TransactionController(TransactionService service) {
        this.service = service;
    }

    /** List all transactions, optionally filtered by {@code ?category=}. */
    @GetMapping("/transactions")
    public List<Transaction> list(@RequestParam(required = false) Category category) {
        return service.findAll(category);
    }

    /** Fetch a single transaction by id. */
    @GetMapping("/transactions/{id}")
    public Transaction get(@PathVariable Long id) {
        return service.findById(id);
    }

    /** Create a transaction and return it with a {@code Location} header. */
    @PostMapping("/transactions")
    public ResponseEntity<Transaction> create(
            @Valid @RequestBody TransactionRequest request,
            UriComponentsBuilder uriBuilder) {
        Transaction created = service.create(request);
        URI location = uriBuilder.path("/transactions/{id}")
                .buildAndExpand(created.getId())
                .toUri();
        return ResponseEntity.created(location).body(created);
    }

    /** Replace an existing transaction. */
    @PutMapping("/transactions/{id}")
    public Transaction update(
            @PathVariable Long id,
            @Valid @RequestBody TransactionRequest request) {
        return service.update(id, request);
    }

    /** Delete a transaction by id. */
    @DeleteMapping("/transactions/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }

    /** Aggregated income, expenses, and net balance across all transactions. */
    @GetMapping("/summary")
    public SummaryResponse summary() {
        return service.summarize();
    }
}
