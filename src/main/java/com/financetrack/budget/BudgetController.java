
package com.financetrack.budget;

import org.springframework.beans.factory.annotation.Autowired;

import com.financetrack.customer.CustomerRepository;
import com.financetrack.expense.ExpenseRepository;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;

@RestController
@RequestMapping("/api/v1/budgets")
public class BudgetController {
    private final BudgetService service;

    @Autowired
    public BudgetController(BudgetService service) {
        this.service = service;
    }

    /** Compatibility constructor for existing controller unit tests. */
    public BudgetController(BudgetRepository budgetRepository,
            CustomerRepository customerRepository,
            ExpenseRepository expenseRepository) {
        this(new BudgetService(budgetRepository, customerRepository, expenseRepository));
    }

    public record BudgetRequest(
            @NotNull Long customerId,
            @NotBlank String category,
            @NotBlank
            @Pattern(regexp = "\\d{4}-(0[1-9]|1[0-2])")
            String month,
            @NotNull @DecimalMin("0.01") BigDecimal limitAmount
    ) {}

    public record BudgetResponse(
            Long id,
            Long customerId,
            String category,
            String month,
            BigDecimal limitAmount
    ) {}

    public record BudgetSummary(
            Long budgetId,
            String category,
            String month,
            BigDecimal budgetAmount,
            BigDecimal spentAmount,
            BigDecimal remainingAmount,
            boolean exceeded
    ) {}

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public BudgetResponse createBudget(
            @Valid @RequestBody BudgetRequest request) {
        return service.createBudget(request);
    }

    @GetMapping
    public Page<BudgetResponse> getBudgets(
            @RequestParam(required = false) Long customerId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        return service.getBudgets(customerId, page, size);
    }

    @GetMapping("/{id}/summary")
    public BudgetSummary getBudgetSummary(
            @PathVariable Long id) {
        return service.getBudgetSummary(id);
    }

    @GetMapping("/{id}")
    public BudgetResponse getBudget(@PathVariable Long id) {
        return service.getBudget(id);
    }

    @PutMapping("/{id}")
    public BudgetResponse updateBudget(
            @PathVariable Long id,
            @Valid @RequestBody BudgetRequest request) {
        return service.updateBudget(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteBudget(@PathVariable Long id) {
        service.deleteBudget(id);
    }
}
