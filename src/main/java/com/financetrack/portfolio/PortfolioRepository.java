package com.financetrack.portfolio;

import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PortfolioRepository extends JpaRepository<PortfolioHolding, Long> {
    Page<PortfolioHolding> findByCustomer_Id(Long customerId, Pageable pageable);
    List<PortfolioHolding> findAllByCustomer_Id(Long customerId);
}
