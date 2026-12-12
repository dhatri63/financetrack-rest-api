package com.financetrack.loan;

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

class LoanRepaymentControllerTest {
    private LoanRepository loans;
    private LoanRepaymentRepository repayments;
    private LoanRepaymentController controller;
    private Loan loan;
    private LocalDate date;

    @BeforeEach void setup() {
        loans = mock(LoanRepository.class);
        repayments = mock(LoanRepaymentRepository.class);
        controller = new LoanRepaymentController(loans, repayments);
        loan = mock(Loan.class);
        when(loan.getId()).thenReturn(1L);
        when(loan.getTenureMonths()).thenReturn(12);
        date = LocalDate.of(2027, 1, 12);
    }

    private LoanRepaymentController.RepaymentRequest request(int number) {
        return new LoanRepaymentController.RepaymentRequest(
                number, new BigDecimal("10661.85"), date);
    }

    private LoanRepayment repayment() {
        LoanRepayment r = new LoanRepayment();
        r.setLoan(loan);
        r.setInstallmentNumber(1);
        r.setAmountPaid(new BigDecimal("10661.85"));
        r.setPaymentDate(date);
        return r;
    }

    @Test void recordPaymentPersistsValidInstallment() {
        when(loans.findById(1L)).thenReturn(Optional.of(loan));
        when(repayments.existsByLoan_IdAndInstallmentNumber(1L, 1))
                .thenReturn(false);
        when(repayments.save(any(LoanRepayment.class)))
                .thenAnswer(inv -> inv.getArgument(0));
        var result = controller.recordPayment(1L, request(1));
        assertEquals(1L, result.loanId());
        assertEquals(1, result.installmentNumber());
        assertEquals(date, result.paymentDate());
        assertEquals(0, new BigDecimal("10661.85").compareTo(result.amountPaid()));
    }

    @Test void missingLoanCannotReceivePayment() {
        when(loans.findById(99L)).thenReturn(Optional.empty());
        var ex = assertThrows(ResponseStatusException.class,
                () -> controller.recordPayment(99L, request(1)));
        assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
        verify(repayments, never()).save(any());
    }

    @Test void installmentBeyondTenureIsRejected() {
        when(loans.findById(1L)).thenReturn(Optional.of(loan));
        var ex = assertThrows(ResponseStatusException.class,
                () -> controller.recordPayment(1L, request(13)));
        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
        verify(repayments, never()).save(any());
    }

    @Test void duplicateInstallmentIsRejected() {
        when(loans.findById(1L)).thenReturn(Optional.of(loan));
        when(repayments.existsByLoan_IdAndInstallmentNumber(1L, 1))
                .thenReturn(true);
        var ex = assertThrows(ResponseStatusException.class,
                () -> controller.recordPayment(1L, request(1)));
        assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());
        verify(repayments, never()).save(any());
    }

    @Test void listRepaymentsForLoan() {
        when(loans.existsById(1L)).thenReturn(true);
        var pageable = PageRequest.of(0, 10);
        when(repayments.findByLoan_Id(1L, pageable))
                .thenReturn(new PageImpl<>(List.of(repayment()), pageable, 1));
        var result = controller.getRepayments(1L, 0, 10);
        assertEquals(1, result.getContent().size());
        assertEquals(1L, result.getContent().get(0).loanId());
        verify(repayments).findByLoan_Id(1L, pageable);
    }

    @Test void listMissingLoanReturns404() {
        when(loans.existsById(99L)).thenReturn(false);
        var ex = assertThrows(ResponseStatusException.class,
                () -> controller.getRepayments(99L, 0, 10));
        assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
    }

    @Test void invalidNegativePageReturns400() {
        when(loans.existsById(1L)).thenReturn(true);
        var ex = assertThrows(ResponseStatusException.class,
                () -> controller.getRepayments(1L, -1, 10));
        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
    }

    @Test void invalidZeroSizeReturns400() {
        when(loans.existsById(1L)).thenReturn(true);
        var ex = assertThrows(ResponseStatusException.class,
                () -> controller.getRepayments(1L, 0, 0));
        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
    }

    @Test void invalidOversizedSizeReturns400() {
        when(loans.existsById(1L)).thenReturn(true);
        var ex = assertThrows(ResponseStatusException.class,
                () -> controller.getRepayments(1L, 0, 101));
        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
    }
}
