package com.financetrack.search;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.financetrack.search.SearchController.CustomerResult;
import com.financetrack.search.SearchController.HoldingResult;

import com.financetrack.customer.CustomerRepository;
import com.financetrack.portfolio.PortfolioHolding;
import com.financetrack.portfolio.PortfolioRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.server.ResponseStatusException;

/** Search endpoints for staff/admin; covered by the existing /api/v1/** security rule. */
@Service
@Transactional
public class SearchService {
    private final CustomerRepository customers;
    private final PortfolioRepository portfolios;

    public SearchService(CustomerRepository customers, PortfolioRepository portfolios) {
        this.customers = customers;
        this.portfolios = portfolios;
    }


    private PageRequest checkedPage(int page, int size) {
        if (page < 0 || size < 1 || size > 100) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "page must be nonnegative and size must be 1 through 100");
        }
        return PageRequest.of(page, size);
    }

    private String checkedQuery(String query, int maxLength) {
        if (query == null || query.trim().isEmpty() || query.trim().length() > maxLength) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Search query is required and must be at most " + maxLength + " characters");
        }
        return query.trim();
    }

    @Transactional(readOnly = true)
    public Page<CustomerResult> searchCustomers(
            @RequestParam String q,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        String search = checkedQuery(q, 80);
        return customers.findByNameContainingIgnoreCaseOrEmailContainingIgnoreCase(
                search, search, checkedPage(page, size))
                .map(c -> new CustomerResult(c.getId(), c.getName(), c.getEmail(), c.getCity()));
    }

    @Transactional(readOnly = true)
    public Page<HoldingResult> searchPortfolios(
            @RequestParam String symbol,
            @RequestParam(required = false) Long customerId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        String search = checkedQuery(symbol, 20);
        if (customerId != null && customerId <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "customerId must be positive");
        }
        PageRequest pageable = checkedPage(page, size);
        Page<PortfolioHolding> results = customerId == null
                ? portfolios.findBySymbolContainingIgnoreCase(search, pageable)
                : portfolios.findBySymbolContainingIgnoreCaseAndCustomer_Id(
                        search, customerId, pageable);
        return results.map(h -> new HoldingResult(h.getId(), h.getCustomer().getId(),
                h.getSymbol(), h.getQuantity(), h.getTotalCost(), h.getCurrentPrice()));
    }
}
