package com.financetrack.my;

import com.financetrack.budget.Budget;
import com.financetrack.budget.BudgetRepository;
import com.financetrack.customer.Customer;
import com.financetrack.expense.Expense;
import com.financetrack.expense.ExpenseRepository;
import com.financetrack.loan.Loan;
import com.financetrack.loan.LoanRepository;
import com.financetrack.portfolio.PortfolioHolding;
import com.financetrack.portfolio.PortfolioRepository;
import com.financetrack.security.AppUser;
import com.financetrack.security.AppUserRepository;
import com.financetrack.security.Role;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.server.ResponseStatusException;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

class MyFinanceControllerTest {
    private final AppUserRepository users = mock(AppUserRepository.class);
    private final ExpenseRepository expenses = mock(ExpenseRepository.class);
    private final BudgetRepository budgets = mock(BudgetRepository.class);
    private final LoanRepository loans = mock(LoanRepository.class);
    private final PortfolioRepository portfolios = mock(PortfolioRepository.class);
    private final MyFinanceController controller =
            new MyFinanceController(users, expenses, budgets, loans, portfolios);
    private final Jwt jwt = mock(Jwt.class);
    private final Customer customer = mock(Customer.class);
    private final AppUser user = mock(AppUser.class);

    @BeforeEach
    void linkedUser() {
        when(jwt.getSubject()).thenReturn("user@example.com");
        when(users.findByEmailIgnoreCase("user@example.com")).thenReturn(Optional.of(user));
        when(user.getRole()).thenReturn(Role.USER);
        when(user.getCustomer()).thenReturn(customer);
        when(customer.getId()).thenReturn(42L);
    }

    @Test
    void profileUsesLinkedCustomer() {
        when(customer.getName()).thenReturn("Test User");
        when(customer.getEmail()).thenReturn("user@example.com");
        var profile = controller.profile(jwt);
        assertEquals(42L, profile.id());
        assertEquals("Test User", profile.name());
    }

    @Test
    void expensesOnlyQueryCurrentUserCustomerId() {
        Expense e = mock(Expense.class);
        when(e.getCategory()).thenReturn("Food");
        when(expenses.findByCustomer_Id(eq(42L), eq(PageRequest.of(0,10))))
                .thenReturn(new PageImpl<>(List.of(e)));
        var result = controller.expenses(jwt, 0, 10);
        assertEquals(1, result.getTotalElements());
        assertEquals("Food", result.getContent().get(0).category());
        verify(expenses).findByCustomer_Id(42L, PageRequest.of(0,10));
    }

    @Test
    void budgetsOnlyQueryCurrentUserCustomerId() {
        Budget b = mock(Budget.class);
        when(b.getMonth()).thenReturn("2026-12");
        when(budgets.findByCustomer_Id(eq(42L), eq(PageRequest.of(1,5))))
                .thenReturn(new PageImpl<>(List.of(b)));
        assertEquals("2026-12", controller.budgets(jwt, 1, 5).getContent().get(0).month());
        verify(budgets).findByCustomer_Id(42L, PageRequest.of(1,5));
    }

    @Test
    void loansOnlyQueryCurrentUserCustomerId() {
        Loan l = mock(Loan.class);
        when(l.getPrincipalAmount()).thenReturn(new BigDecimal("120000"));
        when(loans.findByCustomer_Id(eq(42L), eq(PageRequest.of(0,10))))
                .thenReturn(new PageImpl<>(List.of(l)));
        assertEquals(new BigDecimal("120000"),
                controller.loans(jwt, 0, 10).getContent().get(0).principalAmount());
        verify(loans).findByCustomer_Id(42L, PageRequest.of(0,10));
    }

    @Test
    void portfoliosOnlyQueryCurrentUserCustomerId() {
        PortfolioHolding h = mock(PortfolioHolding.class);
        when(h.getSymbol()).thenReturn("TEST");
        when(portfolios.findByCustomer_Id(eq(42L), eq(PageRequest.of(0,10))))
                .thenReturn(new PageImpl<>(List.of(h)));
        assertEquals("TEST", controller.portfolios(jwt, 0, 10).getContent().get(0).symbol());
        verify(portfolios).findByCustomer_Id(42L, PageRequest.of(0,10));
    }

    @Test
    void rejectsUnauthenticatedRequest() {
        assertEquals(401, assertThrows(ResponseStatusException.class,
                () -> controller.profile(null)).getStatusCode().value());
    }

    @Test
    void rejectsNonUserRoleEvenIfDatabaseLinked() {
        when(user.getRole()).thenReturn(Role.STAFF);
        assertEquals(403, assertThrows(ResponseStatusException.class,
                () -> controller.profile(jwt)).getStatusCode().value());
    }

    @Test
    void rejectsAccountWithoutCustomer() {
        when(user.getCustomer()).thenReturn(null);
        assertEquals(403, assertThrows(ResponseStatusException.class,
                () -> controller.profile(jwt)).getStatusCode().value());
    }

    @Test
    void rejectsOversizedPagination() {
        assertEquals(400, assertThrows(ResponseStatusException.class,
                () -> controller.expenses(jwt, 0, 500)).getStatusCode().value());
    }
}
