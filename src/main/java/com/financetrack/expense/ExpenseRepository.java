
package com.financetrack.expense;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.LocalDate;

public interface ExpenseRepository
        extends JpaRepository<Expense, Long> {

    Page<Expense> findByCustomer_Id(
            Long customerId, Pageable pageable);

    @Query("""
        SELECT COALESCE(SUM(e.amount), 0)
        FROM Expense e
        WHERE e.customer.id = :customerId
          AND LOWER(e.category) = LOWER(:category)
          AND e.expenseDate >= :startDate
          AND e.expenseDate < :endDate
        """)
    BigDecimal calculateTotalSpent(
            @Param("customerId") Long customerId,
            @Param("category") String category,
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate);
}