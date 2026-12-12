
package com.financetrack.budget;

import com.financetrack.customer.Customer;
import com.financetrack.customer.CustomerRepository;
import com.financetrack.expense.ExpenseRepository;

import org.junit.jupiter.api.Test;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.eq;

class BudgetControllerTest {

    private BudgetController setup(BigDecimal spent) {
        BudgetRepository budgets = mock(BudgetRepository.class);
        CustomerRepository customers = mock(CustomerRepository.class);
        ExpenseRepository expenses = mock(ExpenseRepository.class);

        Budget budget = mock(Budget.class);
        Customer customer = mock(Customer.class);

        when(budgets.findById(1L))
                .thenReturn(Optional.of(budget));

        when(budget.getId()).thenReturn(1L);
        when(budget.getCustomer()).thenReturn(customer);
        when(customer.getId()).thenReturn(1L);
        when(budget.getCategory()).thenReturn("Groceries");
        when(budget.getMonth()).thenReturn("2026-12");
        when(budget.getLimitAmount())
                .thenReturn(new BigDecimal("10000"));

        when(expenses.calculateTotalSpent(
                eq(1L),
                eq("Groceries"),
                eq(LocalDate.of(2026, 12, 1)),
                eq(LocalDate.of(2027, 1, 1))
        )).thenReturn(spent);

        return new BudgetController(budgets, customers, expenses);
    }

    @Test
    void calculatesRemainingBudget() {
        BudgetController controller =
                setup(new BigDecimal("2000"));

        var result = controller.getBudgetSummary(1L);

        assertEquals(0, result.remainingAmount()
                .compareTo(new BigDecimal("8000")));
        assertFalse(result.exceeded());
    }

    @Test
    void detectsExceededBudget() {
        BudgetController controller =
                setup(new BigDecimal("12000"));

        var result = controller.getBudgetSummary(1L);

        assertEquals(0, result.remainingAmount()
                .compareTo(new BigDecimal("-2000")));
        assertTrue(result.exceeded());
    }
}