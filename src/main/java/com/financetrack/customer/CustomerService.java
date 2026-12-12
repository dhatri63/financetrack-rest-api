
package com.financetrack.customer;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.server.ResponseStatusException;

@Service
@Validated
@Transactional
public class CustomerService {

    private final CustomerRepository repository;

    public CustomerService(CustomerRepository repository) {
        this.repository = repository;
    }

    // Add a new customer
    public Customer createCustomer(
            @Valid @RequestBody Customer customer) {

        return repository.save(customer);
    }

    // Get customers with pagination
    public Page<Customer> getAllCustomers(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {

        return repository.findAll(
                PageRequest.of(page, size)
        );
    }

    // Get customer by ID
    public Customer getCustomer(@PathVariable Long id) {

        return repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Customer not found"
                ));
    }

    // Update customer
    public Customer updateCustomer(
            @PathVariable Long id,
            @Valid @RequestBody Customer updated) {

        Customer customer = getCustomer(id);

        customer.setName(updated.getName());
        customer.setEmail(updated.getEmail());
        customer.setCity(updated.getCity());

        return repository.save(customer);
    }

    // Delete customer
    public void deleteCustomer(@PathVariable Long id) {

        Customer customer = getCustomer(id);
        repository.delete(customer);
    }
}