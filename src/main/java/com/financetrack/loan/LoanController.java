
package com.financetrack.loan;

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
@RequestMapping("/api/v1/loans")
public class LoanController {
    private final LoanService service;

    @Autowired
    public LoanController(LoanService service) {
        this.service = service;
    }

    /** Compatibility constructor for existing controller unit tests. */
    public LoanController(LoanRepository loanRepository,
            CustomerRepository customerRepository) {
        this(new LoanService(loanRepository, customerRepository));
    }

    public record LoanRequest(
            @NotNull Long customerId,
            @NotNull @DecimalMin("0.01") BigDecimal principalAmount,
            @NotNull @DecimalMin("0.00") BigDecimal annualInterestRate,
            @NotNull @Min(1) @Max(480) Integer tenureMonths,
            @NotNull LocalDate firstEmiDate
    ) {}

    public record LoanResponse(
            Long id,
            Long customerId,
            BigDecimal principalAmount,
            BigDecimal annualInterestRate,
            Integer tenureMonths,
            LocalDate firstEmiDate,
            BigDecimal monthlyEmi
    ) {}

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public LoanResponse createLoan(
            @Valid @RequestBody LoanRequest request) {
        return service.createLoan(request);
    }

    @GetMapping
    public Page<LoanResponse> getLoans(
            @RequestParam(required = false) Long customerId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        return service.getLoans(customerId, page, size);
    }

    @GetMapping("/{id}")
    public LoanResponse getLoan(@PathVariable Long id) {
        return service.getLoan(id);
    }

    @PutMapping("/{id}")
    public LoanResponse updateLoan(
            @PathVariable Long id,
            @Valid @RequestBody LoanRequest request) {
        return service.updateLoan(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteLoan(@PathVariable Long id) {
        service.deleteLoan(id);
    }
}
