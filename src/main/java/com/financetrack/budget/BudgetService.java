
package com.financetrack.budget;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.financetrack.budget.BudgetController.BudgetRequest;
import com.financetrack.budget.BudgetController.BudgetResponse;
import com.financetrack.budget.BudgetController.BudgetSummary;

import com.financetrack.customer.Customer;
import com.financetrack.customer.CustomerRepository;
import com.financetrack.expense.ExpenseRepository;
import jakarta.validation.Valid;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;

@Service
@Validated
@Transactional
public class BudgetService {

    private final BudgetRepository budgetRepository;
    private final CustomerRepository customerRepository;
    private final ExpenseRepository expenseRepository;

    public BudgetService(
            BudgetRepository budgetRepository,
            CustomerRepository customerRepository,
            ExpenseRepository expenseRepository) {

        this.budgetRepository = budgetRepository;
        this.customerRepository = customerRepository;
        this.expenseRepository = expenseRepository;
    }


    private BudgetResponse toResponse(Budget budget) {
        return new BudgetResponse(
                budget.getId(),
                budget.getCustomer().getId(),
                budget.getCategory(),
                budget.getMonth(),
                budget.getLimitAmount()
        );
    }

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


    public BudgetResponse getBudget(@PathVariable Long id) {
        return toResponse(findBudget(id));
    }

    private Budget findBudget(Long id) {
        return budgetRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Budget not found"));
    }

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

    public void deleteBudget(@PathVariable Long id) {
        budgetRepository.delete(findBudget(id));
    }

}