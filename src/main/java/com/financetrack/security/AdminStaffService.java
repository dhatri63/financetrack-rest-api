package com.financetrack.security;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.financetrack.security.AdminStaffController.StaffRequest;
import com.financetrack.security.AdminStaffController.StaffResponse;

import jakarta.validation.Valid;
import java.util.Locale;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.server.ResponseStatusException;

@Service
@Validated
@Transactional
public class AdminStaffService {
    private final AppUserRepository users;
    private final PasswordEncoder passwords;

    public AdminStaffService(AppUserRepository users, PasswordEncoder passwords) {
        this.users = users;
        this.passwords = passwords;
    }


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
