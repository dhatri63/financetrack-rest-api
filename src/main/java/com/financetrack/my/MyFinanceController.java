package com.financetrack.my;

import com.financetrack.budget.BudgetRepository;
import com.financetrack.customer.Customer;
import com.financetrack.expense.ExpenseRepository;
import com.financetrack.loan.LoanRepository;
import com.financetrack.portfolio.PortfolioRepository;
import com.financetrack.security.AppUser;
import com.financetrack.security.AppUserRepository;
import com.financetrack.security.Role;
import java.math.BigDecimal;
import java.time.LocalDate;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

/** Read-only USER endpoints. Customer ID is always derived from the signed JWT and DB. */
@RestController
@RequestMapping("/api/v1/my")
@Transactional(readOnly = true)
public class MyFinanceController {
    private final AppUserRepository users;
    private final ExpenseRepository expenses;
    private final BudgetRepository budgets;
    private final LoanRepository loans;
    private final PortfolioRepository portfolios;

    public MyFinanceController(AppUserRepository users, ExpenseRepository expenses,
            BudgetRepository budgets, LoanRepository loans,
            PortfolioRepository portfolios) {
        this.users = users;
        this.expenses = expenses;
        this.budgets = budgets;
        this.loans = loans;
        this.portfolios = portfolios;
    }

    private Customer ownCustomer(Jwt jwt) {
        if (jwt == null || jwt.getSubject() == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Login required");
        }
        AppUser user = users.findByEmailIgnoreCase(jwt.getSubject())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED, "Account not found"));
        if (user.getRole() != Role.USER || user.getCustomer() == null) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "No customer profile linked");
        }
        return user.getCustomer();
    }

    private PageRequest paging(int page, int size) {
        if (page < 0 || size < 1 || size > 100) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Use page >= 0 and size between 1 and 100");
        }
        return PageRequest.of(page, size);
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
        Customer c = ownCustomer(jwt);
        return new Profile(c.getId(), c.getName(), c.getEmail(), c.getCity());
    }

    @GetMapping("/expenses")
    public Page<ExpenseView> expenses(@AuthenticationPrincipal Jwt jwt,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        Long customerId = ownCustomer(jwt).getId();
        return expenses.findByCustomer_Id(customerId, paging(page, size)).map(e ->
                new ExpenseView(e.getId(), e.getCategory(), e.getAmount(), e.getExpenseDate()));
    }

    @GetMapping("/budgets")
    public Page<BudgetView> budgets(@AuthenticationPrincipal Jwt jwt,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        Long customerId = ownCustomer(jwt).getId();
        return budgets.findByCustomer_Id(customerId, paging(page, size)).map(b ->
                new BudgetView(b.getId(), b.getCategory(), b.getMonth(), b.getLimitAmount()));
    }

    @GetMapping("/loans")
    public Page<LoanView> loans(@AuthenticationPrincipal Jwt jwt,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        Long customerId = ownCustomer(jwt).getId();
        return loans.findByCustomer_Id(customerId, paging(page, size)).map(l ->
                new LoanView(l.getId(), l.getPrincipalAmount(), l.getAnnualInterestRate(),
                        l.getTenureMonths(), l.getFirstEmiDate()));
    }

    @GetMapping("/portfolios")
    public Page<HoldingView> portfolios(@AuthenticationPrincipal Jwt jwt,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        Long customerId = ownCustomer(jwt).getId();
        return portfolios.findByCustomer_Id(customerId, paging(page, size)).map(h ->
                new HoldingView(h.getId(), h.getSymbol(), h.getQuantity(),
                        h.getTotalCost(), h.getCurrentPrice()));
    }
}
