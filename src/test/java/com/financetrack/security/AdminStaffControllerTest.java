package com.financetrack.security;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.server.ResponseStatusException;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class AdminStaffControllerTest {
    private AppUserRepository users;
    private PasswordEncoder passwords;
    private AdminStaffController controller;

    @BeforeEach
    void setUp() {
        users = mock(AppUserRepository.class);
        passwords = mock(PasswordEncoder.class);
        controller = new AdminStaffController(users, passwords);
    }

    @Test
    void staffCreationAlwaysUsesStaffRoleAndHashedPassword() {
        when(passwords.encode("strong-password-123")).thenReturn("hashed-value");
        when(users.save(any(AppUser.class))).thenAnswer(inv -> inv.getArgument(0));
        var result = controller.createStaff(new AdminStaffController.StaffRequest(
                " STAFF@EXAMPLE.COM ", "strong-password-123"));
        assertEquals("STAFF", result.role());
        assertEquals("staff@example.com", result.email());
        verify(users).save(argThat(user -> user.getRole() == Role.STAFF
                && user.getPasswordHash().equals("hashed-value")));
    }

    @Test
    void duplicateStaffEmailReturns409() {
        when(users.existsByEmailIgnoreCase("staff@example.com")).thenReturn(true);
        var error = assertThrows(ResponseStatusException.class,
                () -> controller.createStaff(new AdminStaffController.StaffRequest(
                        "STAFF@example.com", "strong-password-123")));
        assertEquals(HttpStatus.CONFLICT, error.getStatusCode());
        verify(users, never()).save(any());
    }
}
