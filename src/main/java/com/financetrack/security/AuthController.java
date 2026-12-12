package com.financetrack.security;

import com.financetrack.customer.Customer;
import com.financetrack.customer.CustomerRepository;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {
    private final AppUserRepository users;
    private final CustomerRepository customers;
    private final PasswordEncoder passwords;
    private final JwtEncoder jwtEncoder;

    public AuthController(AppUserRepository users, CustomerRepository customers,
            PasswordEncoder passwords, JwtEncoder jwtEncoder) {
        this.users = users;
        this.customers = customers;
        this.passwords = passwords;
        this.jwtEncoder = jwtEncoder;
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

    private AccountResponse account(AppUser user) {
        return new AccountResponse(user.getId(), user.getEmail(), user.getRole().name(),
                user.getCustomer() == null ? null : user.getCustomer().getId());
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    @Transactional
    public AccountResponse register(@Valid @RequestBody RegisterRequest request) {
        String email = request.email().trim().toLowerCase(Locale.ROOT);
        if (users.existsByEmailIgnoreCase(email) || customers.existsByEmailIgnoreCase(email)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Email already registered");
        }
        Customer customer = new Customer();
        customer.setName(request.name());
        customer.setEmail(email);
        customer.setCity(request.city());
        customer = customers.save(customer);

        AppUser user = new AppUser();
        user.setEmail(email);
        user.setPasswordHash(passwords.encode(request.password()));
        user.setRole(Role.USER); // Public registration can never create STAFF or ADMIN.
        user.setCustomer(customer);
        return account(users.save(user));
    }

    @PostMapping("/login")
    public LoginResponse login(@Valid @RequestBody LoginRequest request) {
        AppUser user = users.findByEmailIgnoreCase(request.email().trim())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED, "Invalid email or password"));
        if (!passwords.matches(request.password(), user.getPasswordHash())) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid email or password");
        }
        Instant now = Instant.now();
        long expirySeconds = Duration.ofHours(1).getSeconds();
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer("financetrack")
                .subject(user.getEmail())
                .issuedAt(now)
                .expiresAt(now.plusSeconds(expirySeconds))
                .claim("roles", List.of(user.getRole().name()))
                .build();
        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
        String token = jwtEncoder.encode(JwtEncoderParameters.from(header, claims))
                .getTokenValue();
        return new LoginResponse("Bearer", token, expirySeconds, user.getRole().name());
    }

    @GetMapping("/me")
    @Transactional(readOnly = true)
    public AccountResponse me(@AuthenticationPrincipal Jwt jwt) {
        AppUser user = users.findByEmailIgnoreCase(jwt.getSubject())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED));
        return account(user);
    }
}
