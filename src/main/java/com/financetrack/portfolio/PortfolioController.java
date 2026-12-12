package com.financetrack.portfolio;

import org.springframework.beans.factory.annotation.Autowired;

import com.financetrack.customer.CustomerRepository;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import java.math.BigDecimal;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/portfolios")
public class PortfolioController {
    private final PortfolioService service;

    @Autowired
    public PortfolioController(PortfolioService service) {
        this.service = service;
    }

    /** Compatibility constructor for existing controller unit tests. */
    public PortfolioController(PortfolioRepository portfolioRepository,
                               CustomerRepository customerRepository) {
        this(new PortfolioService(portfolioRepository, customerRepository));
    }

    public record HoldingRequest(
            @NotNull @Positive Long customerId,
            @NotBlank String symbol,
            @NotNull @DecimalMin("0.000001") @Digits(integer = 14, fraction = 6)
            BigDecimal quantity,
            @NotNull @DecimalMin("0.01") BigDecimal investedAmount,
            @Pattern(regexp = "(?i)INR|RUPEES|LAKH|LAKHS") String amountUnit,
            @NotNull @DecimalMin("0.00") BigDecimal currentPrice
    ) {}

    public record SplitRequest(
            @NotNull @Positive @Max(1000) Integer newShares,
            @NotNull @Positive @Max(1000) Integer oldShares
    ) {}

    public record HoldingResponse(
            Long id,
            Long customerId,
            String symbol,
            BigDecimal quantity,
            BigDecimal totalCostRupees,
            BigDecimal averageCostPerShareRupees,
            BigDecimal currentPriceRupees,
            BigDecimal marketValueRupees,
            BigDecimal profitLossRupees
    ) {}

    public record PortfolioSummary(
            Long customerId,
            int holdingCount,
            BigDecimal totalInvestedRupees,
            BigDecimal currentValueRupees,
            BigDecimal profitLossRupees
    ) {}

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public HoldingResponse create(@Valid @RequestBody HoldingRequest request) {
        return service.create(request);
    }

    @GetMapping
    public Page<HoldingResponse> list(@RequestParam(required = false) Long customerId,
                                      @RequestParam(defaultValue = "0") int page,
                                      @RequestParam(defaultValue = "10") int size) {
        return service.list(customerId, page, size);
    }

    @GetMapping("/summary")
    public PortfolioSummary summary(@RequestParam Long customerId) {
        return service.summary(customerId);
    }

    @GetMapping("/{id}")
    public HoldingResponse get(@PathVariable Long id) {
        return service.get(id);
    }

    @PutMapping("/{id}")
    public HoldingResponse update(@PathVariable Long id,
                                  @Valid @RequestBody HoldingRequest request) {
        return service.update(id, request);
    }

    @PatchMapping("/{id}/split")
    public HoldingResponse applySplit(@PathVariable Long id,
                                      @Valid @RequestBody SplitRequest request) {
        return service.applySplit(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        service.delete(id);
    }
}
