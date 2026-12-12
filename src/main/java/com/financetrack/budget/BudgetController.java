
package com.financetrack.budget;

import com.financetrack.customer.Customer;
import com.financetrack.customer.CustomerRepository;
import com.financetrack.expense.ExpenseRepository;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;

@RestController
@RequestMapping("/api/v1/budgets")
public class BudgetController {

    private final BudgetRepository budgetRepository;
    private final CustomerRepository customerRepository;
    private final ExpenseRepository expenseRepository;

    public BudgetController(
            BudgetRepository budgetRepository,
            CustomerRepository customerRepository,
            ExpenseRepository expenseRepository) {

        this.budgetRepository = budgetRepository;
        this.customerRepository = customerRepository;
        this.expenseRepository = expenseRepository;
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

    private BudgetResponse toResponse(Budget budget) {
        return new BudgetResponse(
                budget.getId(),
                budget.getCustomer().getId(),
                budget.getCategory(),
                budget.getMonth(),
                budget.getLimitAmount()
        );
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public BudgetResponse createBudget(
            @Valid @RequestBody BudgetRequest request) {

        Customer customer = customerRepository
                .findById(request.customerId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Customer not found"
                ));

        Budget budget = new Budget();
        budget.setCustomer(customer);
        budget.setCategory(request.category());
        budget.setMonth(request.month());
        budget.setLimitAmount(request.limitAmount());

        return toResponse(budgetRepository.save(budget));
    }

    @GetMapping
    public Page<BudgetResponse> getBudgets(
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

        Page<Budget> budgets = customerId == null
                ? budgetRepository.findAll(pageable)
                : budgetRepository.findByCustomer_Id(
                        customerId, pageable);

        return budgets.map(this::toResponse);
    }

    @GetMapping("/{id}/summary")
    public BudgetSummary getBudgetSummary(
            @PathVariable Long id) {

        Budget budget = budgetRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Budget not found"
                ));

        YearMonth yearMonth =
                YearMonth.parse(budget.getMonth());

        LocalDate startDate = yearMonth.atDay(1);
        LocalDate endDate = yearMonth.plusMonths(1).atDay(1);

        BigDecimal spent = expenseRepository.calculateTotalSpent(
                budget.getCustomer().getId(),
                budget.getCategory(),
                startDate,
                endDate
        );

        BigDecimal remaining =
                budget.getLimitAmount().subtract(spent);

        return new BudgetSummary(
                budget.getId(),
                budget.getCategory(),
                budget.getMonth(),
                budget.getLimitAmount(),
                spent,
                remaining,
                remaining.signum() < 0
        );
    }


    @GetMapping("/{id}")
    public BudgetResponse getBudget(@PathVariable Long id) {
        return toResponse(findBudget(id));
    }

    private Budget findBudget(Long id) {
        return budgetRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Budget not found"));
    }

    @PutMapping("/{id}")
    public BudgetResponse updateBudget(
            @PathVariable Long id,
            @Valid @RequestBody BudgetRequest request) {

        Budget budget = findBudget(id);
        Customer customer = customerRepository.findById(request.customerId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Customer not found"));
        budget.setCustomer(customer);
        budget.setCategory(request.category());
        budget.setMonth(request.month());
        budget.setLimitAmount(request.limitAmount());
        return toResponse(budgetRepository.save(budget));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteBudget(@PathVariable Long id) {
        budgetRepository.delete(findBudget(id));
    }

}