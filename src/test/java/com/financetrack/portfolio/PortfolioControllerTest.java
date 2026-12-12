package com.financetrack.portfolio;

import com.financetrack.customer.Customer;
import com.financetrack.customer.CustomerRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

class PortfolioControllerTest {
    private PortfolioRepository portfolios;
    private CustomerRepository customers;
    private PortfolioController controller;
    private Customer customer;

    @BeforeEach
    void setUp() {
        portfolios = mock(PortfolioRepository.class);
        customers = mock(CustomerRepository.class);
        controller = new PortfolioController(portfolios, customers);
        customer = mock(Customer.class);
        when(customer.getId()).thenReturn(1L);
        when(portfolios.save(any(PortfolioHolding.class))).thenAnswer(call -> call.getArgument(0));
    }

    private PortfolioHolding holding(String symbol, String quantity, String cost, String price) {
        PortfolioHolding h = new PortfolioHolding();
        h.setCustomer(customer);
        h.setSymbol(symbol);
        h.setQuantity(new BigDecimal(quantity));
        h.setTotalCost(new BigDecimal(cost));
        h.setCurrentPrice(new BigDecimal(price));
        return h;
    }

    private PortfolioController.HoldingRequest request(String unit) {
        return new PortfolioController.HoldingRequest(1L, "  test  ",
                new BigDecimal("10"), new BigDecimal("1"), unit,
                new BigDecimal("12000"));
    }

    private void assertMoney(String expected, BigDecimal actual) {
        assertEquals(0, new BigDecimal(expected).compareTo(actual));
    }

    @Test
    void createConvertsLakhsToRupeesAndUppercasesSymbol() {
        when(customers.findById(1L)).thenReturn(Optional.of(customer));
        var result = controller.create(request("LAKH"));
        assertEquals("TEST", result.symbol());
        assertMoney("100000", result.totalCostRupees());
        assertMoney("120000", result.marketValueRupees());
        assertMoney("20000", result.profitLossRupees());
        assertMoney("10000", result.averageCostPerShareRupees());
        verify(portfolios).save(any(PortfolioHolding.class));
    }

    @Test
    void createDefaultsToRupeesWhenUnitMissing() {
        when(customers.findById(1L)).thenReturn(Optional.of(customer));
        var result = controller.create(request(null));
        assertMoney("1", result.totalCostRupees());
        assertMoney("119999", result.profitLossRupees());
    }

    @Test
    void createRejectsUnknownUnit() {
        when(customers.findById(1L)).thenReturn(Optional.of(customer));
        var error = assertThrows(ResponseStatusException.class,
                () -> controller.create(request("DOLLAR")));
        assertEquals(HttpStatus.BAD_REQUEST, error.getStatusCode());
        verify(portfolios, never()).save(any());
    }

    @Test
    void createRejectsMissingCustomer() {
        when(customers.findById(1L)).thenReturn(Optional.empty());
        var error = assertThrows(ResponseStatusException.class,
                () -> controller.create(request("INR")));
        assertEquals(HttpStatus.NOT_FOUND, error.getStatusCode());
    }

    @Test
    void getReturnsHoldingValueAndProfit() {
        when(portfolios.findById(3L)).thenReturn(Optional.of(
                holding("ABC", "4", "100", "30")));
        var result = controller.get(3L);
        assertMoney("120", result.marketValueRupees());
        assertMoney("20", result.profitLossRupees());
    }

    @Test
    void getMissingHoldingReturns404() {
        when(portfolios.findById(3L)).thenReturn(Optional.empty());
        var error = assertThrows(ResponseStatusException.class, () -> controller.get(3L));
        assertEquals(HttpStatus.NOT_FOUND, error.getStatusCode());
    }

    @Test
    void updateChangesInvestmentAndSymbol() {
        when(portfolios.findById(3L)).thenReturn(Optional.of(
                holding("OLD", "2", "200", "150")));
        when(customers.findById(1L)).thenReturn(Optional.of(customer));
        var result = controller.update(3L, request("LAKH"));
        assertEquals("TEST", result.symbol());
        assertMoney("100000", result.totalCostRupees());
        assertMoney("10", result.quantity());
    }

    @Test
    void splitPreservesInvestedAmountAndMarketValue() {
        var h = holding("ABC", "10", "100000", "12000");
        when(portfolios.findById(5L)).thenReturn(Optional.of(h));
        var result = controller.applySplit(5L,
                new PortfolioController.SplitRequest(2, 1));
        assertMoney("20", result.quantity());
        assertMoney("6000", result.currentPriceRupees());
        assertMoney("100000", result.totalCostRupees());
        assertMoney("120000", result.marketValueRupees());
        assertMoney("20000", result.profitLossRupees());
    }

    @Test
    void reverseSplitPreservesMarketValue() {
        var h = holding("ABC", "10", "100", "30");
        when(portfolios.findById(5L)).thenReturn(Optional.of(h));
        var result = controller.applySplit(5L,
                new PortfolioController.SplitRequest(1, 2));
        assertMoney("5", result.quantity());
        assertMoney("60", result.currentPriceRupees());
        assertMoney("300", result.marketValueRupees());
    }

    @Test
    void summaryTotalsMultipleHoldings() {
        when(customers.existsById(1L)).thenReturn(true);
        when(portfolios.findAllByCustomer_Id(1L)).thenReturn(List.of(
                holding("ABC", "2", "100", "60"),
                holding("XYZ", "3", "150", "40")));
        var result = controller.summary(1L);
        assertEquals(2, result.holdingCount());
        assertMoney("250", result.totalInvestedRupees());
        assertMoney("240", result.currentValueRupees());
        assertMoney("-10", result.profitLossRupees());
    }

    @Test
    void summaryMissingCustomerReturns404() {
        var error = assertThrows(ResponseStatusException.class,
                () -> controller.summary(99L));
        assertEquals(HttpStatus.NOT_FOUND, error.getStatusCode());
    }

    @Test
    void listAllHoldings() {
        var page = new PageImpl<>(List.of(holding("ABC", "2", "100", "60")));
        when(portfolios.findAll(any(PageRequest.class))).thenReturn(page);
        var result = controller.list(null, 0, 10);
        assertEquals(1, result.getTotalElements());
        assertEquals("ABC", result.getContent().get(0).symbol());
    }

    @Test
    void listByCustomer() {
        var page = new PageImpl<>(List.of(holding("ABC", "2", "100", "60")));
        when(portfolios.findByCustomer_Id(eq(1L), any(PageRequest.class))).thenReturn(page);
        var result = controller.list(1L, 0, 10);
        assertEquals(1, result.getContent().size());
        verify(portfolios).findByCustomer_Id(eq(1L), any(PageRequest.class));
    }

    @Test
    void listRejectsInvalidPagination() {
        assertEquals(HttpStatus.BAD_REQUEST,
                assertThrows(ResponseStatusException.class,
                        () -> controller.list(null, -1, 10)).getStatusCode());
        assertEquals(HttpStatus.BAD_REQUEST,
                assertThrows(ResponseStatusException.class,
                        () -> controller.list(null, 0, 101)).getStatusCode());
    }

    @Test
    void deleteRemovesExistingHolding() {
        var h = holding("ABC", "1", "50", "55");
        when(portfolios.findById(3L)).thenReturn(Optional.of(h));
        controller.delete(3L);
        verify(portfolios).delete(h);
    }
}
