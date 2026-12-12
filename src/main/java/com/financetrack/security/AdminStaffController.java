package com.financetrack.security;

import org.springframework.beans.factory.annotation.Autowired;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/admin")
public class AdminStaffController {
    private final AdminStaffService service;

    @Autowired
    public AdminStaffController(AdminStaffService service) {
        this.service = service;
    }

    /** Compatibility constructor for existing controller unit tests. */
    public AdminStaffController(AppUserRepository users, PasswordEncoder passwords) {
        this(new AdminStaffService(users, passwords));
    }

    public record StaffRequest(
            @NotBlank @Email String email,
            @NotBlank @Size(min = 12, max = 72) String password) {}

    public record StaffResponse(Long id, String email, String role) {}

    @PostMapping("/staff")
    @ResponseStatus(HttpStatus.CREATED)
    public StaffResponse createStaff(@Valid @RequestBody StaffRequest request) {
        return service.createStaff(request);
    }
}
