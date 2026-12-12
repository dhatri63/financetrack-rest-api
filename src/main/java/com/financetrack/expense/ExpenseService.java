
package com.financetrack.expense;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.financetrack.expense.ExpenseController.ExpenseRequest;
import com.financetrack.expense.ExpenseController.ExpenseResponse;

import com.financetrack.customer.Customer;
import com.financetrack.customer.CustomerRepository;

import jakarta.validation.Valid;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.server.ResponseStatusException;


@Service
@Validated
@Transactional
public class ExpenseService {

    private final ExpenseRepository expenseRepository;
    private final CustomerRepository customerRepository;

    public ExpenseService(
            ExpenseRepository expenseRepository,
            CustomerRepository customerRepository) {

        this.expenseRepository = expenseRepository;
        this.customerRepository = customerRepository;
    }


    private ExpenseResponse toResponse(Expense expense) {
        return new ExpenseResponse(
                expense.getId(),
                expense.getCustomer().getId(),
                expense.getCategory(),
                expense.getAmount(),
                expense.getExpenseDate()
        );
    }

    // Create an expense
    public ExpenseResponse createExpense(
            @Valid @RequestBody ExpenseRequest request) {

        Customer customer = customerRepository
                .findById(request.customerId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Customer not found"
                ));

        Expense expense = new Expense();
        expense.setCustomer(customer);
        expense.setCategory(request.category());
        expense.setAmount(request.amount());
        expense.setExpenseDate(request.expenseDate());

        return toResponse(expenseRepository.save(expense));
    }

    // Get expenses with optional customer filter
    public Page<ExpenseResponse> getExpenses(
            @RequestParam(required = false) Long customerId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {

        if (page < 0 || size < 1 || size > 100) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid pagination values"
            );
        }

        PageRequest pageable = PageRequest.of(page, size);

        Page<Expense> expenses = customerId == null
                ? expenseRepository.findAll(pageable)
                : expenseRepository.findByCustomer_Id(
                        customerId, pageable);

        return expenses.map(this::toResponse);
    }


    // Retrieve one expense
    public ExpenseResponse getExpense(@PathVariable Long id) {
        return toResponse(findExpense(id));
    }

    private Expense findExpense(Long id) {
        return expenseRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Expense not found"));
    }

    public ExpenseResponse updateExpense(
            @PathVariable Long id,
            @Valid @RequestBody ExpenseRequest request) {

        Expense expense = findExpense(id);
        Customer customer = customerRepository.findById(request.customerId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Customer not found"));
        expense.setCustomer(customer);
        expense.setCategory(request.category());
        expense.setAmount(request.amount());
        expense.setExpenseDate(request.expenseDate());
        return toResponse(expenseRepository.save(expense));
    }

    public void deleteExpense(@PathVariable Long id) {
        expenseRepository.delete(findExpense(id));
    }

}