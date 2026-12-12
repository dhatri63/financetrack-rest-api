
package com.financetrack.expense;

import org.springframework.beans.factory.annotation.Autowired;

import com.financetrack.customer.CustomerRepository;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDate;

@RestController
@RequestMapping("/api/v1/expenses")
public class ExpenseController {
    private final ExpenseService service;

    @Autowired
    public ExpenseController(ExpenseService service) {
        this.service = service;
    }

    /** Compatibility constructor for existing controller unit tests. */
    public ExpenseController(ExpenseRepository expenseRepository,
            CustomerRepository customerRepository) {
        this(new ExpenseService(expenseRepository, customerRepository));
    }

    public record ExpenseRequest(
            @NotNull Long customerId,
            @NotBlank String category,
            @NotNull @DecimalMin("0.01") BigDecimal amount,
            @NotNull LocalDate expenseDate
    ) {}

    public record ExpenseResponse(
            Long id,
            Long customerId,
            String category,
            BigDecimal amount,
            LocalDate expenseDate
    ) {}

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ExpenseResponse createExpense(
            @Valid @RequestBody ExpenseRequest request) {
        return service.createExpense(request);
    }

    @GetMapping
    public Page<ExpenseResponse> getExpenses(
            @RequestParam(required = false) Long customerId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        return service.getExpenses(customerId, page, size);
    }

    @GetMapping("/{id}")
    public ExpenseResponse getExpense(@PathVariable Long id) {
        return service.getExpense(id);
    }

    @PutMapping("/{id}")
    public ExpenseResponse updateExpense(
            @PathVariable Long id,
            @Valid @RequestBody ExpenseRequest request) {
        return service.updateExpense(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteExpense(@PathVariable Long id) {
        service.deleteExpense(id);
    }
}
