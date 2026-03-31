// ============================================================
// Auth DTOs
// ============================================================
package com.busbooking.dto;

import com.busbooking.entity.User;
import jakarta.validation.constraints.*;
import lombok.*;

// ---- LoginRequest ----
@Data
@NoArgsConstructor
@AllArgsConstructor
class LoginRequest {
    @NotBlank @Email
    private String email;
    @NotBlank @Size(min = 6)
    private String password;
}

// ---- RegisterRequest ----
@Data
@NoArgsConstructor
@AllArgsConstructor
class RegisterRequest {
    @NotBlank
    private String fullName;
    @NotBlank @Email
    private String email;
    @NotBlank @Size(min = 6)
    private String password;
    private String phone;
    private User.Role role = User.Role.ROLE_USER;
}

// ---- JwtResponse ----
@Data
@NoArgsConstructor
@AllArgsConstructor
class JwtResponse {
    private String token;
    private String type = "Bearer";
    private Long id;
    private String email;
    private String fullName;
    private String role;

    public JwtResponse(String token, Long id, String email, String fullName, String role) {
        this.token = token;
        this.id = id;
        this.email = email;
        this.fullName = fullName;
        this.role = role;
    }
}

// ---- ApiResponse ----
@Data
@NoArgsConstructor
@AllArgsConstructor
class ApiResponse {
    private boolean success;
    private String message;
    private Object data;

    public ApiResponse(boolean success, String message) {
        this.success = success;
        this.message = message;
    }
}

// ---- BookingRequest ----
@Data
@NoArgsConstructor
@AllArgsConstructor
class BookingRequest {
    @NotNull
    private Long routeId;
    @NotNull
    private String travelDate; // yyyy-MM-dd
    @NotEmpty
    private java.util.List<Integer> seatNumbers;
}

// ---- PaymentRequest ----
@Data
@NoArgsConstructor
@AllArgsConstructor
class PaymentRequest {
    @NotNull
    private Long bookingId;
    @NotNull
    private com.busbooking.entity.Payment.PaymentMethod paymentMethod;
    private String upiId;
    private String cardNumber;
}
