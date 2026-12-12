package com.financetrack.loan;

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

class LoanControllerTest {
    private LoanRepository loans;
    private CustomerRepository customers;
    private LoanController controller;
    private Customer customer;
    private LocalDate date;

    @BeforeEach void setup() {
        loans = mock(LoanRepository.class);
        customers = mock(CustomerRepository.class);
        controller = new LoanController(loans, customers);
        customer = mock(Customer.class);
        when(customer.getId()).thenReturn(1L);
        date = LocalDate.of(2027, 1, 10);
    }

    private Loan loan(String annualRate) {
        Loan loan = new Loan();
        loan.setCustomer(customer);
        loan.setPrincipalAmount(new BigDecimal("120000"));
        loan.setAnnualInterestRate(new BigDecimal(annualRate));
        loan.setTenureMonths(12);
        loan.setFirstEmiDate(date);
        return loan;
    }

    @Test void createLoanCalculatesInterestBearingEmi() {
        when(customers.findById(1L)).thenReturn(Optional.of(customer));
        when(loans.save(any(Loan.class))).thenAnswer(inv -> inv.getArgument(0));
        var result = controller.createLoan(new LoanController.LoanRequest(
                1L, new BigDecimal("120000"), new BigDecimal("12"), 12, date));
        assertEquals(1L, result.customerId());
        assertEquals(0, new BigDecimal("10661.85").compareTo(result.monthlyEmi()));
        verify(loans).save(any(Loan.class));
    }

    @Test void loanWithZeroInterestHasSimpleMonthlyEmi() {
        when(loans.findById(1L)).thenReturn(Optional.of(loan("0")));
        var result = controller.getLoan(1L);
        assertEquals(0, new BigDecimal("10000.00").compareTo(result.monthlyEmi()));
    }

    @Test void createLoanRejectsUnknownCustomer() {
        when(customers.findById(99L)).thenReturn(Optional.empty());
        var request = new LoanController.LoanRequest(
                99L, new BigDecimal("12000"), BigDecimal.ZERO, 12, date);
        var ex = assertThrows(ResponseStatusException.class,
                () -> controller.createLoan(request));
        assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
        verify(loans, never()).save(any());
    }

    @Test void listAllLoansAndCalculateEmi() {
        var pageable = PageRequest.of(0, 10);
        when(loans.findAll(pageable))
                .thenReturn(new PageImpl<>(List.of(loan("0")), pageable, 1));
        var result = controller.getLoans(null, 0, 10);
        assertEquals(1, result.getTotalElements());
        assertEquals(0, new BigDecimal("10000").compareTo(
                result.getContent().get(0).monthlyEmi()));
    }

    @Test void listLoansForOneCustomer() {
        var pageable = PageRequest.of(1, 2);
        when(loans.findByCustomer_Id(1L, pageable))
                .thenReturn(new PageImpl<>(List.of(loan("0")), pageable, 3));
        var result = controller.getLoans(1L, 1, 2);
        assertEquals(1L, result.getContent().get(0).customerId());
        verify(loans).findByCustomer_Id(1L, pageable);
    }

    @Test void rejectNegativePage() {
        var ex = assertThrows(ResponseStatusException.class,
                () -> controller.getLoans(null, -1, 10));
        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
    }

    @Test void rejectZeroPageSize() {
        var ex = assertThrows(ResponseStatusException.class,
                () -> controller.getLoans(null, 0, 0));
        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
    }

    @Test void rejectOversizedPageSize() {
        var ex = assertThrows(ResponseStatusException.class,
                () -> controller.getLoans(null, 0, 101));
        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
    }

    @Test void getLoanReturnsItsData() {
        when(loans.findById(1L)).thenReturn(Optional.of(loan("12")));
        var result = controller.getLoan(1L);
        assertEquals(12, result.tenureMonths());
        assertEquals(new BigDecimal("120000"), result.principalAmount());
        assertEquals(date, result.firstEmiDate());
    }

    @Test void getLoanRejectsUnknownId() {
        when(loans.findById(99L)).thenReturn(Optional.empty());
        var ex = assertThrows(ResponseStatusException.class,
                () -> controller.getLoan(99L));
        assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
    }
}
