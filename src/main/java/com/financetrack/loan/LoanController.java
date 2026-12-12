
package com.financetrack.loan;

import com.financetrack.customer.Customer;
import com.financetrack.customer.CustomerRepository;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;
import java.time.LocalDate;

@RestController
@RequestMapping("/api/v1/loans")
public class LoanController {

    private final LoanRepository loanRepository;
    private final CustomerRepository customerRepository;

    public LoanController(
            LoanRepository loanRepository,
            CustomerRepository customerRepository) {
        this.loanRepository = loanRepository;
        this.customerRepository = customerRepository;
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

    private BigDecimal calculateEmi(Loan loan) {

        BigDecimal principal = loan.getPrincipalAmount();
        int months = loan.getTenureMonths();

        BigDecimal rate = loan.getAnnualInterestRate()
                .divide(new BigDecimal("1200"), MathContext.DECIMAL64);

        if (rate.signum() == 0) {
            return principal.divide(
                    BigDecimal.valueOf(months),
                    2, RoundingMode.HALF_UP);
        }

        BigDecimal factor = BigDecimal.ONE.add(rate)
                .pow(months, MathContext.DECIMAL64);

        return principal.multiply(rate)
                .multiply(factor)
                .divide(factor.subtract(BigDecimal.ONE),
                        2, RoundingMode.HALF_UP);
    }

    private LoanResponse toResponse(Loan loan) {
        return new LoanResponse(
                loan.getId(),
                loan.getCustomer().getId(),
                loan.getPrincipalAmount(),
                loan.getAnnualInterestRate(),
                loan.getTenureMonths(),
                loan.getFirstEmiDate(),
                calculateEmi(loan)
        );
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public LoanResponse createLoan(
            @Valid @RequestBody LoanRequest request) {

        Customer customer = customerRepository
                .findById(request.customerId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Customer not found"));

        Loan loan = new Loan();
        loan.setCustomer(customer);
        loan.setPrincipalAmount(request.principalAmount());
        loan.setAnnualInterestRate(request.annualInterestRate());
        loan.setTenureMonths(request.tenureMonths());
        loan.setFirstEmiDate(request.firstEmiDate());

        return toResponse(loanRepository.save(loan));
    }

    @GetMapping
    public Page<LoanResponse> getLoans(
            @RequestParam(required = false) Long customerId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {

        if (page < 0 || size < 1 || size > 100) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Invalid pagination");
        }

        PageRequest pageable = PageRequest.of(page, size);

        Page<Loan> loans = customerId == null
                ? loanRepository.findAll(pageable)
                : loanRepository.findByCustomer_Id(customerId, pageable);

        return loans.map(this::toResponse);
    }

    @GetMapping("/{id}")
    public LoanResponse getLoan(@PathVariable Long id) {
        Loan loan = loanRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Loan not found"));

        return toResponse(loan);
    }


    @PutMapping("/{id}")
    public LoanResponse updateLoan(
            @PathVariable Long id,
            @Valid @RequestBody LoanRequest request) {

        Loan loan = loanRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Loan not found"));
        Customer customer = customerRepository.findById(request.customerId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Customer not found"));
        loan.setCustomer(customer);
        loan.setPrincipalAmount(request.principalAmount());
        loan.setAnnualInterestRate(request.annualInterestRate());
        loan.setTenureMonths(request.tenureMonths());
        loan.setFirstEmiDate(request.firstEmiDate());
        return toResponse(loanRepository.save(loan));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteLoan(@PathVariable Long id) {
        Loan loan = loanRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Loan not found"));
        // DB foreign key restrictions prevent deleting loans with repayments.
        loanRepository.delete(loan);
    }

}