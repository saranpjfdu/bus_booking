package com.busbooking.controller;

import com.busbooking.entity.User;
import com.busbooking.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * USER MODULE
 * Assigned to: Team Member 2
 * Base URL: /api/users
 * Handles: Profile view/update, password change
 */
@RestController
@RequestMapping("/api/users")
@CrossOrigin(origins = "*")
public class UserController {

    @Autowired private UserRepository userRepository;
    @Autowired private PasswordEncoder passwordEncoder;

    // --------------------------------------------------------
    // GET /api/users/me  — get logged-in user profile
    // --------------------------------------------------------
    @GetMapping("/me")
    public ResponseEntity<?> getMyProfile(Authentication authentication) {
        String email = authentication.getName();
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("User not found"));

        // Never return password
        return ResponseEntity.ok(Map.of(
                "id",        user.getId(),
                "fullName",  user.getFullName(),
                "email",     user.getEmail(),
                "phone",     user.getPhone() != null ? user.getPhone() : "",
                "role",      user.getRole().name(),
                "active",    user.isActive(),
                "createdAt", user.getCreatedAt().toString()
        ));
    }

    // --------------------------------------------------------
    // PUT /api/users/me  — update profile
    // --------------------------------------------------------
    @PutMapping("/me")
    public ResponseEntity<?> updateMyProfile(Authentication authentication,
                                              @RequestBody Map<String, String> req) {
        String email = authentication.getName();
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("User not found"));

        if (req.containsKey("fullName") && !req.get("fullName").isBlank()) {
            user.setFullName(req.get("fullName"));
        }
        if (req.containsKey("phone")) {
            user.setPhone(req.get("phone"));
        }

        userRepository.save(user);
        return ResponseEntity.ok(Map.of("message", "Profile updated successfully"));
    }

    // --------------------------------------------------------
    // PUT /api/users/me/change-password
    // --------------------------------------------------------
    @PutMapping("/me/change-password")
    public ResponseEntity<?> changePassword(Authentication authentication,
                                             @RequestBody Map<String, String> req) {
        String currentPassword = req.get("currentPassword");
        String newPassword     = req.get("newPassword");

        if (currentPassword == null || newPassword == null || newPassword.length() < 6) {
            return ResponseEntity.badRequest()
                    .body(Map.of("message", "New password must be at least 6 characters"));
        }

        String email = authentication.getName();
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("User not found"));

        if (!passwordEncoder.matches(currentPassword, user.getPassword())) {
            return ResponseEntity.badRequest()
                    .body(Map.of("message", "Current password is incorrect"));
        }

        user.setPassword(passwordEncoder.encode(newPassword));
        userRepository.save(user);

        return ResponseEntity.ok(Map.of("message", "Password changed successfully"));
    }

    // --------------------------------------------------------
    // DELETE /api/users/me — deactivate own account
    // --------------------------------------------------------
    @DeleteMapping("/me")
    public ResponseEntity<?> deactivateAccount(Authentication authentication) {
        String email = authentication.getName();
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("User not found"));
        user.setActive(false);
        userRepository.save(user);
        return ResponseEntity.ok(Map.of("message", "Account deactivated successfully"));
    }
}
