package com.financetrack.security;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.Locale;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/v1/admin")
public class AdminStaffController {
    private final AppUserRepository users;
    private final PasswordEncoder passwords;

    public AdminStaffController(AppUserRepository users, PasswordEncoder passwords) {
        this.users = users;
        this.passwords = passwords;
    }

    public record StaffRequest(
            @NotBlank @Email String email,
            @NotBlank @Size(min = 12, max = 72) String password) {}

    public record StaffResponse(Long id, String email, String role) {}

    @PostMapping("/staff")
    @ResponseStatus(HttpStatus.CREATED)
    public StaffResponse createStaff(@Valid @RequestBody StaffRequest request) {
        String email = request.email().trim().toLowerCase(Locale.ROOT);
        if (users.existsByEmailIgnoreCase(email)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Email already registered");
        }
        AppUser staff = new AppUser();
        staff.setEmail(email);
        staff.setPasswordHash(passwords.encode(request.password()));
        staff.setRole(Role.STAFF);
        AppUser saved = users.save(staff);
        return new StaffResponse(saved.getId(), saved.getEmail(), saved.getRole().name());
    }
}
