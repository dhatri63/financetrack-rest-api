package com.financetrack.budget;

import com.financetrack.customer.Customer;
import com.financetrack.customer.CustomerRepository;
import com.financetrack.expense.ExpenseRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class BudgetOperationsTest {
    private BudgetRepository budgets;
    private CustomerRepository customers;
    private ExpenseRepository expenses;
    private BudgetController controller;
    private Customer customer;

    @BeforeEach void setup() {
        budgets = mock(BudgetRepository.class);
        customers = mock(CustomerRepository.class);
        expenses = mock(ExpenseRepository.class);
        controller = new BudgetController(budgets, customers, expenses);
        customer = mock(Customer.class);
        when(customer.getId()).thenReturn(1L);
    }

    private Budget budget() {
        Budget budget = new Budget();
        budget.setCustomer(customer);
        budget.setCategory("Groceries");
        budget.setMonth("2026-12");
        budget.setLimitAmount(new BigDecimal("10000"));
        return budget;
    }

    @Test void createBudgetForExistingCustomer() {
        when(customers.findById(1L)).thenReturn(Optional.of(customer));
        when(budgets.save(any(Budget.class))).thenAnswer(inv -> inv.getArgument(0));
        var result = controller.createBudget(new BudgetController.BudgetRequest(
                1L, "Groceries", "2026-12", new BigDecimal("10000")));
        assertEquals("Groceries", result.category());
        assertEquals("2026-12", result.month());
        assertEquals(1L, result.customerId());
        verify(budgets).save(any(Budget.class));
    }

    @Test void createBudgetRejectsUnknownCustomer() {
        when(customers.findById(99L)).thenReturn(Optional.empty());
        var request = new BudgetController.BudgetRequest(
                99L, "Food", "2026-12", BigDecimal.TEN);
        var ex = assertThrows(ResponseStatusException.class,
                () -> controller.createBudget(request));
        assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
        verify(budgets, never()).save(any());
    }

    @Test void listBudgetsWithNoFilter() {
        var pageable = PageRequest.of(0, 10);
        when(budgets.findAll(pageable))
                .thenReturn(new PageImpl<>(List.of(budget()), pageable, 1));
        var result = controller.getBudgets(null, 0, 10);
        assertEquals(1, result.getContent().size());
        assertEquals("Groceries", result.getContent().get(0).category());
        verify(budgets).findAll(pageable);
    }

    @Test void listBudgetsForCustomer() {
        var pageable = PageRequest.of(0, 3);
        when(budgets.findByCustomer_Id(1L, pageable))
                .thenReturn(new PageImpl<>(List.of(budget()), pageable, 1));
        var result = controller.getBudgets(1L, 0, 3);
        assertEquals(1L, result.getContent().get(0).customerId());
        verify(budgets).findByCustomer_Id(1L, pageable);
    }

    @Test void rejectNegativePage() {
        var ex = assertThrows(ResponseStatusException.class,
                () -> controller.getBudgets(null, -1, 10));
        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
    }

    @Test void rejectInvalidPageSize() {
        var ex = assertThrows(ResponseStatusException.class,
                () -> controller.getBudgets(null, 0, 0));
        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
    }

    @Test void rejectOversizedPageSize() {
        var ex = assertThrows(ResponseStatusException.class,
                () -> controller.getBudgets(null, 0, 101));
        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
    }

    @Test void summaryRejectsUnknownBudget() {
        when(budgets.findById(99L)).thenReturn(Optional.empty());
        var ex = assertThrows(ResponseStatusException.class,
                () -> controller.getBudgetSummary(99L));
        assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
    }

    @Test void summaryCanShowExactlyUsedBudget() {
        when(budgets.findById(1L)).thenReturn(Optional.of(budget()));
        when(expenses.calculateTotalSpent(1L, "Groceries",
                LocalDate.of(2026, 12, 1), LocalDate.of(2027, 1, 1)))
                .thenReturn(new BigDecimal("10000"));
        var summary = controller.getBudgetSummary(1L);
        assertEquals(0, summary.remainingAmount().signum());
        assertFalse(summary.exceeded());
    }
}
