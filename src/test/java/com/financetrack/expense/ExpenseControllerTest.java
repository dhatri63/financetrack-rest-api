package com.financetrack.expense;

import com.financetrack.customer.Customer;
import com.financetrack.customer.CustomerRepository;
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

class ExpenseControllerTest {
    private ExpenseRepository expenses;
    private CustomerRepository customers;
    private ExpenseController controller;
    private Customer customer;
    private LocalDate date;

    @BeforeEach void setup() {
        expenses = mock(ExpenseRepository.class);
        customers = mock(CustomerRepository.class);
        controller = new ExpenseController(expenses, customers);
        customer = mock(Customer.class);
        when(customer.getId()).thenReturn(1L);
        date = LocalDate.of(2026, 12, 11);
    }

    private Expense expense() {
        Expense e = new Expense();
        e.setCustomer(customer);
        e.setCategory("Groceries");
        e.setAmount(new BigDecimal("2000"));
        e.setExpenseDate(date);
        return e;
    }

    @Test void createPersistsExpenseForKnownCustomer() {
        when(customers.findById(1L)).thenReturn(Optional.of(customer));
        when(expenses.save(any(Expense.class))).thenAnswer(inv -> inv.getArgument(0));
        var result = controller.createExpense(new ExpenseController.ExpenseRequest(
                1L, "Groceries", new BigDecimal("2000"), date));
        assertEquals(1L, result.customerId());
        assertEquals("Groceries", result.category());
        assertEquals(0, result.amount().compareTo(new BigDecimal("2000")));
        assertEquals(date, result.expenseDate());
        verify(expenses).save(any(Expense.class));
    }

    @Test void createRejectsMissingCustomer() {
        when(customers.findById(99L)).thenReturn(Optional.empty());
        var request = new ExpenseController.ExpenseRequest(
                99L, "Food", BigDecimal.ONE, date);
        var ex = assertThrows(ResponseStatusException.class,
                () -> controller.createExpense(request));
        assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
        verify(expenses, never()).save(any());
    }

    @Test void listAllExpensesWithPagination() {
        var page = PageRequest.of(0, 10);
        when(expenses.findAll(page)).thenReturn(new PageImpl<>(List.of(expense()), page, 1));
        var result = controller.getExpenses(null, 0, 10);
        assertEquals(1, result.getTotalElements());
        assertEquals("Groceries", result.getContent().get(0).category());
        verify(expenses).findAll(page);
    }

    @Test void filterExpensesByCustomer() {
        var page = PageRequest.of(1, 5);
        when(expenses.findByCustomer_Id(1L, page))
                .thenReturn(new PageImpl<>(List.of(expense()), page, 6));
        var result = controller.getExpenses(1L, 1, 5);
        assertEquals(1, result.getNumber());
        assertEquals(1L, result.getContent().get(0).customerId());
        verify(expenses).findByCustomer_Id(1L, page);
    }

    @Test void invalidNegativePageIsBadRequest() {
        var ex = assertThrows(ResponseStatusException.class,
                () -> controller.getExpenses(null, -1, 10));
        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
    }

    @Test void zeroPageSizeIsBadRequest() {
        var ex = assertThrows(ResponseStatusException.class,
                () -> controller.getExpenses(null, 0, 0));
        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
    }

    @Test void oversizedPageSizeIsBadRequest() {
        var ex = assertThrows(ResponseStatusException.class,
                () -> controller.getExpenses(1L, 0, 101));
        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
    }
}
