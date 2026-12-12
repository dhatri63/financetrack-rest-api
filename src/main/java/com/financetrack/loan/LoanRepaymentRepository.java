
package com.financetrack.loan;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface LoanRepaymentRepository
        extends JpaRepository<LoanRepayment, Long> {

    boolean existsByLoan_IdAndInstallmentNumber(
            Long loanId, Integer installmentNumber);

    @EntityGraph(attributePaths = "loan")
    Page<LoanRepayment> findByLoan_Id(
            Long loanId, Pageable pageable);
}