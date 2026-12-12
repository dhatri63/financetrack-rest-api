package com.financetrack.portfolio;

import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PortfolioRepository extends JpaRepository<PortfolioHolding, Long> {
    Page<PortfolioHolding> findByCustomer_Id(Long customerId, Pageable pageable);
    List<PortfolioHolding> findAllByCustomer_Id(Long customerId);

    // Search symbol for all customers, or filter by a single customer.
    Page<PortfolioHolding> findBySymbolContainingIgnoreCase(
            String symbol, Pageable pageable);
    Page<PortfolioHolding> findBySymbolContainingIgnoreCaseAndCustomer_Id(
            String symbol, Long customerId, Pageable pageable);
}
