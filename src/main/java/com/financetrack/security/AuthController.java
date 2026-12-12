package com.financetrack.security;

import org.springframework.beans.factory.annotation.Autowired;

import com.financetrack.customer.CustomerRepository;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {
    private final AuthService service;

    @Autowired
    public AuthController(AuthService service) {
        this.service = service;
    }

    /** Compatibility constructor for existing controller unit tests. */
    public AuthController(AppUserRepository users, CustomerRepository customers,
            PasswordEncoder passwords, JwtEncoder jwtEncoder) {
        this(new AuthService(users, customers, passwords, jwtEncoder));
    }

    public record RegisterRequest(
            @NotBlank String name,
            @NotBlank @Email String email,
            @NotBlank @Size(min = 12, max = 72) String password,
            String city) {}

    public record LoginRequest(@NotBlank String email, @NotBlank String password) {}

    public record AccountResponse(Long id, String email, String role, Long customerId) {}

    public record LoginResponse(String tokenType, String accessToken, long expiresInSeconds,
                                String role) {}

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    @Transactional
    public AccountResponse register(@Valid @RequestBody RegisterRequest request) {
        return service.register(request);
    }

    @PostMapping("/login")
    public LoginResponse login(@Valid @RequestBody LoginRequest request) {
        return service.login(request);
    }

    @GetMapping("/me")
    @Transactional(readOnly = true)
    public AccountResponse me(@AuthenticationPrincipal Jwt jwt) {
        return service.me(jwt);
    }
}
