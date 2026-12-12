package com.financetrack.portfolio;

import com.financetrack.customer.Customer;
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
import java.math.RoundingMode;
import java.util.List;
import java.util.Locale;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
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
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/v1/portfolios")
public class PortfolioController {

    private final PortfolioRepository portfolioRepository;
    private final CustomerRepository customerRepository;

    public PortfolioController(PortfolioRepository portfolioRepository,
                               CustomerRepository customerRepository) {
        this.portfolioRepository = portfolioRepository;
        this.customerRepository = customerRepository;
    }

    // Accepts investment amounts in INR, RUPEES, LAKH or LAKHS.
    // All amounts are normalized and stored in INR.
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

    private BigDecimal money(BigDecimal value) {
        return value.setScale(2, RoundingMode.HALF_UP);
    }

    private BigDecimal normalizeAmount(BigDecimal amount, String unit) {
        String normalizedUnit = unit == null ? "INR" : unit.trim().toUpperCase(Locale.ROOT);
        return switch (normalizedUnit) {
            case "INR", "RUPEES" -> money(amount);
            case "LAKH", "LAKHS" -> money(amount.multiply(new BigDecimal("100000")));
            default -> throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "amountUnit must be INR, RUPEES, LAKH, or LAKHS");
        };
    }

    private HoldingResponse toResponse(PortfolioHolding holding) {
        BigDecimal qty = holding.getQuantity();
        BigDecimal cost = holding.getTotalCost();
        BigDecimal value = money(qty.multiply(holding.getCurrentPrice()));
        BigDecimal average = cost.divide(qty, 2, RoundingMode.HALF_UP);
        return new HoldingResponse(
                holding.getId(), holding.getCustomer().getId(), holding.getSymbol(),
                qty, cost, average, holding.getCurrentPrice(),
                value, value.subtract(cost));
    }

    private PortfolioHolding loadHolding(Long id) {
        return portfolioRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Portfolio holding not found"));
    }

    private void applyRequest(PortfolioHolding holding, HoldingRequest request) {
        Customer customer = customerRepository.findById(request.customerId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Customer not found"));
        holding.setCustomer(customer);
        holding.setSymbol(request.symbol().trim().toUpperCase(Locale.ROOT));
        holding.setQuantity(request.quantity().setScale(6, RoundingMode.UNNECESSARY));
        holding.setTotalCost(normalizeAmount(request.investedAmount(), request.amountUnit()));
        holding.setCurrentPrice(request.currentPrice().setScale(6, RoundingMode.HALF_UP));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public HoldingResponse create(@Valid @RequestBody HoldingRequest request) {
        PortfolioHolding holding = new PortfolioHolding();
        applyRequest(holding, request);
        return toResponse(portfolioRepository.save(holding));
    }

    @GetMapping
    public Page<HoldingResponse> list(@RequestParam(required = false) Long customerId,
                                      @RequestParam(defaultValue = "0") int page,
                                      @RequestParam(defaultValue = "10") int size) {
        if (page < 0 || size < 1 || size > 100) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid pagination");
        }
        PageRequest pageable = PageRequest.of(page, size);
        Page<PortfolioHolding> holdings = customerId == null
                ? portfolioRepository.findAll(pageable)
                : portfolioRepository.findByCustomer_Id(customerId, pageable);
        return holdings.map(this::toResponse);
    }

    @GetMapping("/summary")
    public PortfolioSummary summary(@RequestParam Long customerId) {
        if (!customerRepository.existsById(customerId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Customer not found");
        }
        List<PortfolioHolding> holdings = portfolioRepository.findAllByCustomer_Id(customerId);
        BigDecimal totalCost = BigDecimal.ZERO;
        BigDecimal totalValue = BigDecimal.ZERO;
        for (PortfolioHolding h : holdings) {
            totalCost = totalCost.add(h.getTotalCost());
            totalValue = totalValue.add(h.getQuantity().multiply(h.getCurrentPrice()));
        }
        totalCost = money(totalCost);
        totalValue = money(totalValue);
        return new PortfolioSummary(customerId, holdings.size(),
                totalCost, totalValue, totalValue.subtract(totalCost));
    }

    @GetMapping("/{id}")
    public HoldingResponse get(@PathVariable Long id) {
        return toResponse(loadHolding(id));
    }

    @PutMapping("/{id}")
    public HoldingResponse update(@PathVariable Long id,
                                  @Valid @RequestBody HoldingRequest request) {
        PortfolioHolding holding = loadHolding(id);
        applyRequest(holding, request);
        return toResponse(portfolioRepository.save(holding));
    }

    // Example: {"newShares": 2, "oldShares": 1} for a 2-for-1 stock split.
    // The number of shares doubles and the price per share halves.
    // Total original investment stays unchanged.
    @PatchMapping("/{id}/split")
    public HoldingResponse applySplit(@PathVariable Long id,
                                      @Valid @RequestBody SplitRequest request) {
        PortfolioHolding holding = loadHolding(id);
        BigDecimal newShares = BigDecimal.valueOf(request.newShares());
        BigDecimal oldShares = BigDecimal.valueOf(request.oldShares());
        BigDecimal newQuantity = holding.getQuantity()
                .multiply(newShares)
                .divide(oldShares, 6, RoundingMode.HALF_UP);
        if (newQuantity.signum() <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Stock split resulted in zero shares");
        }
        BigDecimal newPrice = holding.getCurrentPrice()
                .multiply(oldShares)
                .divide(newShares, 6, RoundingMode.HALF_UP);
        holding.setQuantity(newQuantity);
        holding.setCurrentPrice(newPrice);
        return toResponse(portfolioRepository.save(holding));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        portfolioRepository.delete(loadHolding(id));
    }
}
