package com.financetrack.my;

import org.springframework.beans.factory.annotation.Autowired;

import com.financetrack.budget.BudgetRepository;
import com.financetrack.customer.Customer;
import com.financetrack.expense.ExpenseRepository;
import com.financetrack.loan.LoanRepository;
import com.financetrack.portfolio.PortfolioRepository;
import com.financetrack.security.AppUserRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import org.springframework.data.domain.Page;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Read-only USER endpoints. Customer ID is always derived from the signed JWT and DB. */
@RestController
@RequestMapping("/api/v1/my")
@Transactional(readOnly = true)
public class MyFinanceController {
    private final MyFinanceService service;

    @Autowired
    public MyFinanceController(MyFinanceService service) {
        this.service = service;
    }

    /** Compatibility constructor for existing controller unit tests. */
    public MyFinanceController(AppUserRepository users, ExpenseRepository expenses,
            BudgetRepository budgets, LoanRepository loans,
            PortfolioRepository portfolios) {
        this(new MyFinanceService(users, expenses, budgets, loans, portfolios));
    }

    public record Profile(Long id, String name, String email, String city) {}

    public record ExpenseView(Long id, String category, BigDecimal amount, LocalDate expenseDate) {}

    public record BudgetView(Long id, String category, String month, BigDecimal limitAmount) {}

    public record LoanView(Long id, BigDecimal principalAmount, BigDecimal annualInterestRate,
            Integer tenureMonths, LocalDate firstEmiDate) {}

    public record HoldingView(Long id, String symbol, BigDecimal quantity,
            BigDecimal totalCost, BigDecimal currentPrice) {}

    @GetMapping("/profile")
    public Profile profile(@AuthenticationPrincipal Jwt jwt) {
        return service.profile(jwt);
    }

    @GetMapping("/expenses")
    public Page<ExpenseView> expenses(@AuthenticationPrincipal Jwt jwt,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        return service.expenses(jwt, page, size);
    }

    @GetMapping("/budgets")
    public Page<BudgetView> budgets(@AuthenticationPrincipal Jwt jwt,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        return service.budgets(jwt, page, size);
    }

    @GetMapping("/loans")
    public Page<LoanView> loans(@AuthenticationPrincipal Jwt jwt,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        return service.loans(jwt, page, size);
    }

    @GetMapping("/portfolios")
    public Page<HoldingView> portfolios(@AuthenticationPrincipal Jwt jwt,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        return service.portfolios(jwt, page, size);
    }
}
