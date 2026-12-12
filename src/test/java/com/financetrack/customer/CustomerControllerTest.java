package com.financetrack.customer;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class CustomerControllerTest {
    private CustomerRepository repository;
    private CustomerController controller;

    @BeforeEach
    void setup() {
        repository = mock(CustomerRepository.class);
        controller = new CustomerController(repository);
    }

    private Customer customer(String name) {
        Customer c = new Customer();
        c.setName(name);
        c.setEmail(name.toLowerCase().replace(' ', '.') + "@example.com");
        c.setCity("Delhi");
        return c;
    }

    @Test void createSavesCustomer() {
        Customer c = customer("Rahul Sharma");
        when(repository.save(c)).thenReturn(c);
        assertSame(c, controller.createCustomer(c));
        verify(repository).save(c);
    }

    @Test void listUsesRequestedPagination() {
        Customer c = customer("Rahul Sharma");
        when(repository.findAll(PageRequest.of(1, 5)))
                .thenReturn(new PageImpl<>(List.of(c), PageRequest.of(1, 5), 6));
        var result = controller.getAllCustomers(1, 5);
        assertEquals(1, result.getContent().size());
        assertEquals(1, result.getNumber());
        verify(repository).findAll(PageRequest.of(1, 5));
    }

    @Test void getByIdReturnsExistingCustomer() {
        Customer c = customer("Rahul Sharma");
        when(repository.findById(1L)).thenReturn(Optional.of(c));
        assertSame(c, controller.getCustomer(1L));
    }

    @Test void getByIdReturnsNotFoundForMissingCustomer() {
        when(repository.findById(99L)).thenReturn(Optional.empty());
        var ex = assertThrows(ResponseStatusException.class,
                () -> controller.getCustomer(99L));
        assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
    }

    @Test void updateChangesExistingCustomerFields() {
        Customer existing = customer("Rahul Sharma");
        Customer updates = customer("Rahul Updated");
        updates.setCity("Mumbai");
        when(repository.findById(1L)).thenReturn(Optional.of(existing));
        when(repository.save(existing)).thenReturn(existing);
        Customer result = controller.updateCustomer(1L, updates);
        assertEquals("Rahul Updated", result.getName());
        assertEquals("rahul.updated@example.com", result.getEmail());
        assertEquals("Mumbai", result.getCity());
        verify(repository).save(existing);
    }

    @Test void updateRejectsUnknownCustomer() {
        when(repository.findById(99L)).thenReturn(Optional.empty());
        var ex = assertThrows(ResponseStatusException.class,
                () -> controller.updateCustomer(99L, customer("New Customer")));
        assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
        verify(repository, never()).save(any());
    }

    @Test void deleteExistingCustomer() {
        Customer c = customer("Rahul Sharma");
        when(repository.findById(1L)).thenReturn(Optional.of(c));
        controller.deleteCustomer(1L);
        verify(repository).delete(c);
    }

    @Test void deleteRejectsUnknownCustomer() {
        when(repository.findById(99L)).thenReturn(Optional.empty());
        var ex = assertThrows(ResponseStatusException.class,
                () -> controller.deleteCustomer(99L));
        assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
        verify(repository, never()).delete(any());
    }
}
