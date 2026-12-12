package com.financetrack.search;

import org.springframework.beans.factory.annotation.Autowired;

import com.financetrack.customer.CustomerRepository;
import com.financetrack.portfolio.PortfolioRepository;
import java.math.BigDecimal;
import org.springframework.data.domain.Page;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Search endpoints for staff/admin; covered by the existing /api/v1/** security rule. */
@RestController
@RequestMapping("/api/v1/search")
public class SearchController {
    private final SearchService service;

    @Autowired
    public SearchController(SearchService service) {
        this.service = service;
    }

    /** Compatibility constructor for existing controller unit tests. */
    public SearchController(CustomerRepository customers, PortfolioRepository portfolios) {
        this(new SearchService(customers, portfolios));
    }

    public record CustomerResult(Long id, String name, String email, String city) {}

    public record HoldingResult(Long id, Long customerId, String symbol,
                                BigDecimal quantity, BigDecimal totalCostRupees,
                                BigDecimal currentPriceRupees) {}

    @GetMapping("/customers")
    @Transactional(readOnly = true)
    public Page<CustomerResult> searchCustomers(
            @RequestParam String q,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        return service.searchCustomers(q, page, size);
    }

    @GetMapping("/portfolios")
    @Transactional(readOnly = true)
    public Page<HoldingResult> searchPortfolios(
            @RequestParam String symbol,
            @RequestParam(required = false) Long customerId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        return service.searchPortfolios(symbol, customerId, page, size);
    }
}
