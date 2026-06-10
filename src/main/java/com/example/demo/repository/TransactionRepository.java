package com.example.demo.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.example.demo.model.Category;
import com.example.demo.model.Transaction;

/**
 * Spring Data JPA repository for {@link Transaction}.
 * CRUD methods are auto-generated; the finder below is derived from its name.
 */
public interface TransactionRepository extends JpaRepository<Transaction, Long> {

    List<Transaction> findByCategory(Category category);
}
