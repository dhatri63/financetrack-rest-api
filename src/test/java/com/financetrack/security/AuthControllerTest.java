package com.financetrack.security;

import com.financetrack.customer.Customer;
import com.financetrack.customer.CustomerRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class AuthControllerTest {
    private AppUserRepository users;
    private CustomerRepository customers;
    private PasswordEncoder passwords;
    private JwtEncoder encoder;
    private AuthController controller;

    @BeforeEach
    void setUp() {
        users = mock(AppUserRepository.class);
        customers = mock(CustomerRepository.class);
        passwords = mock(PasswordEncoder.class);
        encoder = mock(JwtEncoder.class);
        controller = new AuthController(users, customers, passwords, encoder);
    }

    private AppUser user(String email, Role role) {
        AppUser user = new AppUser();
        user.setEmail(email);
        user.setRole(role);
        user.setPasswordHash("hashed-password");
        return user;
    }

    @Test
    void registrationCreatesUserWithNormalizedEmailAndHashedPassword() {
        when(customers.save(any(Customer.class))).thenAnswer(inv -> inv.getArgument(0));
        when(users.save(any(AppUser.class))).thenAnswer(inv -> inv.getArgument(0));
        when(passwords.encode("strong-password-123")).thenReturn("hashed-password");

        var response = controller.register(new AuthController.RegisterRequest(
                "Test User", " TEST@EXAMPLE.COM ", "strong-password-123", "Delhi"));

        assertEquals("USER", response.role());
        assertEquals("test@example.com", response.email());
        verify(passwords).encode("strong-password-123");
        verify(users).save(argThat(u -> u.getRole() == Role.USER
                && u.getPasswordHash().equals("hashed-password")
                && u.getCustomer() != null));
    }

    @Test
    void registrationRejectsDuplicateLoginEmail() {
        when(users.existsByEmailIgnoreCase("test@example.com")).thenReturn(true);
        var error = assertThrows(ResponseStatusException.class,
                () -> controller.register(new AuthController.RegisterRequest(
                        "Test", "TEST@example.com", "strong-password-123", "Delhi")));
        assertEquals(HttpStatus.CONFLICT, error.getStatusCode());
        verify(customers, never()).save(any());
    }

    @Test
    void registrationRejectsExistingCustomerEmail() {
        when(customers.existsByEmailIgnoreCase("test@example.com")).thenReturn(true);
        var error = assertThrows(ResponseStatusException.class,
                () -> controller.register(new AuthController.RegisterRequest(
                        "Test", "test@example.com", "strong-password-123", "Delhi")));
        assertEquals(HttpStatus.CONFLICT, error.getStatusCode());
    }

    @Test
    void validLoginReturnsJwtAndRole() {
        var user = user("admin@example.com", Role.ADMIN);
        when(users.findByEmailIgnoreCase("admin@example.com"))
                .thenReturn(Optional.of(user));
        when(passwords.matches("correct-password", "hashed-password")).thenReturn(true);
        var jwt = new Jwt("signed-token", Instant.now(), Instant.now().plusSeconds(3600),
                Map.of("alg", "HS256"), Map.of("sub", "admin@example.com"));
        when(encoder.encode(any(JwtEncoderParameters.class))).thenReturn(jwt);

        var result = controller.login(new AuthController.LoginRequest(
                " admin@example.com ", "correct-password"));

        assertEquals("ADMIN", result.role());
        assertEquals("Bearer", result.tokenType());
        assertEquals("signed-token", result.accessToken());
        assertEquals(3600L, result.expiresInSeconds());
        verify(encoder).encode(any(JwtEncoderParameters.class));
    }

    @Test
    void missingLoginEmailReturns401() {
        var error = assertThrows(ResponseStatusException.class,
                () -> controller.login(new AuthController.LoginRequest(
                        "unknown@example.com", "secret")));
        assertEquals(HttpStatus.UNAUTHORIZED, error.getStatusCode());
        verifyNoInteractions(encoder);
    }

    @Test
    void wrongPasswordReturns401() {
        when(users.findByEmailIgnoreCase("admin@example.com"))
                .thenReturn(Optional.of(user("admin@example.com", Role.ADMIN)));
        var error = assertThrows(ResponseStatusException.class,
                () -> controller.login(new AuthController.LoginRequest(
                        "admin@example.com", "incorrect")));
        assertEquals(HttpStatus.UNAUTHORIZED, error.getStatusCode());
        verifyNoInteractions(encoder);
    }

    @Test
    void meReturnsUserAccountDetails() {
        var user = user("user@example.com", Role.USER);
        Customer customer = mock(Customer.class);
        when(customer.getId()).thenReturn(10L);
        user.setCustomer(customer);
        when(users.findByEmailIgnoreCase("user@example.com"))
                .thenReturn(Optional.of(user));
        Jwt jwt = mock(Jwt.class);
        when(jwt.getSubject()).thenReturn("user@example.com");

        var result = controller.me(jwt);
        assertEquals("USER", result.role());
        assertEquals(10L, result.customerId());
    }

    @Test
    void meMissingAccountReturns401() {
        Jwt jwt = mock(Jwt.class);
        when(jwt.getSubject()).thenReturn("deleted@example.com");
        var error = assertThrows(ResponseStatusException.class, () -> controller.me(jwt));
        assertEquals(HttpStatus.UNAUTHORIZED, error.getStatusCode());
    }
}
