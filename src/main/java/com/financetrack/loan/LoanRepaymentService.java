
package com.financetrack.loan;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.financetrack.loan.LoanRepaymentController.RepaymentRequest;
import com.financetrack.loan.LoanRepaymentController.RepaymentResponse;

import jakarta.validation.Valid;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.server.ResponseStatusException;


@Service
@Validated
@Transactional
public class LoanRepaymentService {

    private final LoanRepository loanRepository;
    private final LoanRepaymentRepository repaymentRepository;

    public LoanRepaymentService(
            LoanRepository loanRepository,
            LoanRepaymentRepository repaymentRepository) {

        this.loanRepository = loanRepository;
        this.repaymentRepository = repaymentRepository;
    }


    private RepaymentResponse toResponse(LoanRepayment repayment) {
        return new RepaymentResponse(
                repayment.getId(),
                repayment.getLoan().getId(),
                repayment.getInstallmentNumber(),
                repayment.getAmountPaid(),
                repayment.getPaymentDate()
        );
    }

    public RepaymentResponse recordPayment(
            @PathVariable Long loanId,
            @Valid @RequestBody RepaymentRequest request) {

        Loan loan = loanRepository.findById(loanId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Loan not found"));

        if (request.installmentNumber() > loan.getTenureMonths()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Installment number exceeds loan tenure");
        }

        if (repaymentRepository.existsByLoan_IdAndInstallmentNumber(
                loanId, request.installmentNumber())) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Installment already recorded");
        }

        LoanRepayment repayment = new LoanRepayment();
        repayment.setLoan(loan);
        repayment.setInstallmentNumber(request.installmentNumber());
        repayment.setAmountPaid(request.amountPaid());
        repayment.setPaymentDate(request.paymentDate());

        return toResponse(repaymentRepository.save(repayment));
    }

    public Page<RepaymentResponse> getRepayments(
            @PathVariable Long loanId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {

        if (!loanRepository.existsById(loanId)) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND, "Loan not found");
        }

        if (page < 0 || size < 1 || size > 100) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Invalid pagination");
        }

        return repaymentRepository
                .findByLoan_Id(loanId, PageRequest.of(page, size))
                .map(this::toResponse);
    }


    private LoanRepayment findRepayment(Long loanId, Long repaymentId) {
        LoanRepayment repayment = repaymentRepository.findById(repaymentId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Repayment not found"));
        if (!loanId.equals(repayment.getLoan().getId())) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND, "Repayment not found for this loan");
        }
        return repayment;
    }

    public RepaymentResponse getRepayment(
            @PathVariable Long loanId,
            @PathVariable Long repaymentId) {
        return toResponse(findRepayment(loanId, repaymentId));
    }

    public RepaymentResponse updateRepayment(
            @PathVariable Long loanId,
            @PathVariable Long repaymentId,
            @Valid @RequestBody RepaymentRequest request) {

        LoanRepayment repayment = findRepayment(loanId, repaymentId);
        Loan loan = repayment.getLoan();
        if (request.installmentNumber() > loan.getTenureMonths()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Installment number exceeds loan tenure");
        }
        if (!request.installmentNumber().equals(repayment.getInstallmentNumber()) &&
                repaymentRepository.existsByLoan_IdAndInstallmentNumber(
                        loanId, request.installmentNumber())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "Installment already recorded");
        }
        repayment.setInstallmentNumber(request.installmentNumber());
        repayment.setAmountPaid(request.amountPaid());
        repayment.setPaymentDate(request.paymentDate());
        return toResponse(repaymentRepository.save(repayment));
    }

    public void deleteRepayment(
            @PathVariable Long loanId,
            @PathVariable Long repaymentId) {
        repaymentRepository.delete(findRepayment(loanId, repaymentId));
    }

}