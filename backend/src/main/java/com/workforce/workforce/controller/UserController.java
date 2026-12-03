package com.workforce.workforce.controller;

import com.workforce.workforce.entity.AppUser;
import com.workforce.workforce.entity.Employee;
import com.workforce.workforce.entity.Role;
import com.workforce.workforce.repository.EmployeeRepository;
import com.workforce.workforce.repository.UserRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.Comparator;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/users")
public class UserController {

    private static final int MIN_PASSWORD = 8;

    private final UserRepository users;
    private final EmployeeRepository employees;
    private final PasswordEncoder encoder;

    public UserController(UserRepository users, EmployeeRepository employees, PasswordEncoder encoder) {
        this.users = users;
        this.employees = employees;
        this.encoder = encoder;
    }

    public record CreateForm(Long employeeId, String password, String role) {}

    public record PasswordForm(String password) {}

    public record UserRow(Long id, String email, String role, boolean active,
                          Long employeeId, String employeeName) {}

    private UserRow toRow(AppUser u) {
        Employee e = u.getEmployee();
        return new UserRow(u.getId(), u.getEmail(), u.getRole().name(), u.isActive(),
                e == null ? null : e.getId(),
                e == null ? null : e.getFirstName() + " " + e.getLastName());
    }

    private ResponseEntity<?> error(int status, String text) {
        return ResponseEntity.status(status).body(Map.of("error", text));
    }

    private boolean isPrivileged(Role r) {
        return r == Role.ADMIN || r == Role.HR;
    }

    @GetMapping
    public List<UserRow> list() {
        return users.findAll().stream()
                .sorted(Comparator.comparing(AppUser::getEmail))
                .map(this::toRow)
                .toList();
    }

    @PostMapping
    public ResponseEntity<?> create(@RequestBody CreateForm form, @AuthenticationPrincipal Jwt jwt) {
        if (form.employeeId() == null) {
            return error(400, "Pick an employee");
        }
        if (form.password() == null || form.password().length() < MIN_PASSWORD) {
            return error(400, "Password must be at least " + MIN_PASSWORD + " characters");
        }
        Employee emp = employees.findById(form.employeeId()).orElse(null);
        if (emp == null) {
            return error(400, "Unknown employee");
        }
        if (!"ACTIVE".equals(emp.getStatus())) {
            return error(400, "This employee is not active");
        }

        boolean hasAccount = users.findAll().stream()
                .anyMatch(u -> u.getEmployee() != null && u.getEmployee().getId().equals(emp.getId()));
        if (hasAccount) {
            return error(409, "This employee already has a login account");
        }

        String email = emp.getEmail().trim().toLowerCase();
        if (users.findByEmail(email).isPresent()) {
            return error(409, "An account with the email " + email + " already exists");
        }

        Role role;
        try {
            role = form.role() == null || form.role().isBlank() ? Role.EMPLOYEE : Role.valueOf(form.role());
        } catch (IllegalArgumentException ex) {
            return error(400, "Unknown role");
        }
        if (isPrivileged(role) && !"ADMIN".equals(jwt.getClaimAsString("role"))) {
            return error(403, "Only an Admin can create Admin or HR accounts");
        }

        AppUser u = new AppUser();
        u.setEmail(email);
        u.setPasswordHash(encoder.encode(form.password()));
        u.setRole(role);
        u.setEmployee(emp);
        return ResponseEntity.ok(toRow(users.save(u)));
    }

    @PutMapping("/{id}/password")
    public ResponseEntity<?> resetPassword(@PathVariable Long id, @RequestBody PasswordForm form,
                                           @AuthenticationPrincipal Jwt jwt) {
        AppUser u = users.findById(id).orElse(null);
        if (u == null) {
            return ResponseEntity.notFound().build();
        }
        if (form.password() == null || form.password().length() < MIN_PASSWORD) {
            return error(400, "Password must be at least " + MIN_PASSWORD + " characters");
        }
        if (isPrivileged(u.getRole()) && !"ADMIN".equals(jwt.getClaimAsString("role"))) {
            return error(403, "Only an Admin can change an Admin or HR password");
        }
        u.setPasswordHash(encoder.encode(form.password()));
        users.save(u);
        return ResponseEntity.ok(Map.of("message", "Password updated"));
    }
}
