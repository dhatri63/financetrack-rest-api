package com.financetrack.search;

import com.financetrack.customer.Customer;
import com.financetrack.customer.CustomerRepository;
import com.financetrack.portfolio.PortfolioHolding;
import com.financetrack.portfolio.PortfolioRepository;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

class SearchControllerTest {
    private CustomerRepository customers;
    private PortfolioRepository portfolios;
    private SearchController controller;

    @BeforeEach
    void setup() {
        customers = mock(CustomerRepository.class);
        portfolios = mock(PortfolioRepository.class);
        controller = new SearchController(customers, portfolios);
    }

    @Test
    void findsCustomerByNameAndReturnsPage() {
        Customer c = mock(Customer.class);
        when(c.getId()).thenReturn(4L);
        when(c.getName()).thenReturn("Aarav Mehta");
        when(c.getEmail()).thenReturn("aarav@example.com");
        when(c.getCity()).thenReturn("Delhi");
        when(customers.findByNameContainingIgnoreCaseOrEmailContainingIgnoreCase(
                "aarav", "aarav", PageRequest.of(0, 10)))
                .thenReturn(new PageImpl<>(List.of(c)));
        var page = controller.searchCustomers("aarav", 0, 10);
        assertEquals(1, page.getTotalElements());
        assertEquals("Aarav Mehta", page.getContent().get(0).name());
        assertEquals(4L, page.getContent().get(0).id());
    }

    @Test
    void trimsCustomerSearchTerm() {
        when(customers.findByNameContainingIgnoreCaseOrEmailContainingIgnoreCase(
                "Nisha", "Nisha", PageRequest.of(1, 5)))
                .thenReturn(new PageImpl<>(List.of()));
        assertTrue(controller.searchCustomers("  Nisha  ", 1, 5).isEmpty());
        verify(customers).findByNameContainingIgnoreCaseOrEmailContainingIgnoreCase(
                "Nisha", "Nisha", PageRequest.of(1, 5));
    }

    @Test
    void rejectsBlankCustomerSearch() {
        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> controller.searchCustomers("  ", 0, 10));
        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
        verifyNoInteractions(customers);
    }

    @Test
    void rejectsOverlongCustomerSearch() {
        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> controller.searchCustomers("x".repeat(81), 0, 10));
        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
    }

    @Test
    void rejectsNegativePage() {
        assertEquals(HttpStatus.BAD_REQUEST, assertThrows(ResponseStatusException.class,
                () -> controller.searchCustomers("a", -1, 10)).getStatusCode());
    }

    @Test
    void rejectsPageSizeOver100() {
        assertEquals(HttpStatus.BAD_REQUEST, assertThrows(ResponseStatusException.class,
                () -> controller.searchCustomers("a", 0, 101)).getStatusCode());
    }

    private PortfolioHolding demoHolding() {
        Customer c = mock(Customer.class);
        when(c.getId()).thenReturn(5L);
        PortfolioHolding h = mock(PortfolioHolding.class);
        when(h.getId()).thenReturn(8L);
        when(h.getCustomer()).thenReturn(c);
        when(h.getSymbol()).thenReturn("INFY");
        when(h.getQuantity()).thenReturn(new BigDecimal("10"));
        when(h.getTotalCost()).thenReturn(new BigDecimal("9500"));
        when(h.getCurrentPrice()).thenReturn(new BigDecimal("1035"));
        return h;
    }

    @Test
    void searchesPortfolioBySymbol() {
        PortfolioHolding holding = demoHolding();

        when(portfolios.findBySymbolContainingIgnoreCase("inf", PageRequest.of(0, 10)))
        .thenReturn(new PageImpl<>(List.of(holding)));
        var result = controller.searchPortfolios("inf", null, 0, 10);
        assertEquals("INFY", result.getContent().get(0).symbol());
        assertEquals(5L, result.getContent().get(0).customerId());
        verify(portfolios, never()).findBySymbolContainingIgnoreCaseAndCustomer_Id(
                anyString(), anyLong(), any());
    }

    @Test
    void searchesPortfolioWithCustomerFilter() {
        PortfolioHolding holding = demoHolding();

when(portfolios.findBySymbolContainingIgnoreCaseAndCustomer_Id(
        "INFY", 5L, PageRequest.of(0, 10)))
        .thenReturn(new PageImpl<>(List.of(holding)));
        var result = controller.searchPortfolios(" INFY ", 5L, 0, 10);
        assertEquals(1, result.getTotalElements());
        assertEquals(0, new BigDecimal("9500").compareTo(
                result.getContent().get(0).totalCostRupees()));
    }

    @Test
    void rejectsBlankSymbol() {
        assertEquals(HttpStatus.BAD_REQUEST, assertThrows(ResponseStatusException.class,
                () -> controller.searchPortfolios(" ", null, 0, 10)).getStatusCode());
    }

    @Test
    void rejectsInvalidCustomerId() {
        assertEquals(HttpStatus.BAD_REQUEST, assertThrows(ResponseStatusException.class,
                () -> controller.searchPortfolios("INFY", 0L, 0, 10)).getStatusCode());
    }

    @Test
    void rejectsInvalidPortfolioPageSize() {
        assertEquals(HttpStatus.BAD_REQUEST, assertThrows(ResponseStatusException.class,
                () -> controller.searchPortfolios("INFY", null, 0, 0)).getStatusCode());
    }
}
