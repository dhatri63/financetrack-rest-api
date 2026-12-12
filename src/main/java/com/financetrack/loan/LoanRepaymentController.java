
package com.financetrack.loan;

import org.springframework.beans.factory.annotation.Autowired;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDate;

@RestController
@RequestMapping("/api/v1/loans/{loanId}/repayments")
public class LoanRepaymentController {
    private final LoanRepaymentService service;

    @Autowired
    public LoanRepaymentController(LoanRepaymentService service) {
        this.service = service;
    }

    /** Compatibility constructor for existing controller unit tests. */
    public LoanRepaymentController(LoanRepository loanRepository,
            LoanRepaymentRepository repaymentRepository) {
        this(new LoanRepaymentService(loanRepository, repaymentRepository));
    }

    public record RepaymentRequest(
            @NotNull @Min(1) Integer installmentNumber,
            @NotNull @DecimalMin("0.01") BigDecimal amountPaid,
            @NotNull LocalDate paymentDate
    ) {}

    public record RepaymentResponse(
            Long id,
            Long loanId,
            Integer installmentNumber,
            BigDecimal amountPaid,
            LocalDate paymentDate
    ) {}

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public RepaymentResponse recordPayment(
            @PathVariable Long loanId,
            @Valid @RequestBody RepaymentRequest request) {
        return service.recordPayment(loanId, request);
    }

    @GetMapping
    public Page<RepaymentResponse> getRepayments(
            @PathVariable Long loanId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        return service.getRepayments(loanId, page, size);
    }

    @GetMapping("/{repaymentId}")
    public RepaymentResponse getRepayment(
            @PathVariable Long loanId,
            @PathVariable Long repaymentId) {
        return service.getRepayment(loanId, repaymentId);
    }

    @PutMapping("/{repaymentId}")
    public RepaymentResponse updateRepayment(
            @PathVariable Long loanId,
            @PathVariable Long repaymentId,
            @Valid @RequestBody RepaymentRequest request) {
        return service.updateRepayment(loanId, repaymentId, request);
    }

    @DeleteMapping("/{repaymentId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteRepayment(
            @PathVariable Long loanId,
            @PathVariable Long repaymentId) {
        service.deleteRepayment(loanId, repaymentId);
    }
}
