package com.busbooking.controller;

import com.busbooking.entity.*;
import com.busbooking.repository.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.UUID;

/**
 * PAYMENT MODULE
 * Assigned to: Team Member 4
 * Base URL: /api/payments
 * Handles: Initiate payment, payment status, refund
 *
 * NOTE: This is a MOCK payment gateway. In production,
 * integrate with Razorpay / PayU / Stripe SDK here.
 */
@RestController
@RequestMapping("/api/payments")
@CrossOrigin(origins = "*")
public class PaymentController {

    @Autowired private PaymentRepository paymentRepository;
    @Autowired private BookingRepository bookingRepository;
    @Autowired private UserRepository    userRepository;

    // --------------------------------------------------------
    // POST /api/payments/initiate  — initiate payment for booking
    // --------------------------------------------------------
    @PostMapping("/initiate")
    public ResponseEntity<?> initiatePayment(@RequestBody Map<String, Object> req,
                                              Authentication authentication) {
        Long bookingId = Long.valueOf(req.get("bookingId").toString());
        String methodStr = (String) req.get("paymentMethod");

        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new RuntimeException("Booking not found"));

        // Validate ownership
        String email = authentication.getName();
        if (!booking.getUser().getEmail().equals(email)) {
            return ResponseEntity.status(403).body(Map.of("message", "Access denied"));
        }

        if (booking.getStatus() != Booking.BookingStatus.PENDING) {
            return ResponseEntity.badRequest().body(Map.of(
                    "message", "Booking is not in PENDING state. Current: " + booking.getStatus()
            ));
        }

        // Check if payment already exists
        paymentRepository.findByBookingId(bookingId).ifPresent(p -> {
            throw new RuntimeException("Payment already initiated for this booking");
        });

        Payment payment = Payment.builder()
                .transactionId("TXN-" + UUID.randomUUID().toString().replace("-", "").substring(0, 12).toUpperCase())
                .booking(booking)
                .amount(booking.getTotalAmount())
                .paymentMethod(Payment.PaymentMethod.valueOf(methodStr))
                .status(Payment.PaymentStatus.INITIATED)
                .build();

        Payment saved = paymentRepository.save(payment);

        return ResponseEntity.ok(Map.of(
                "message",       "Payment initiated. Complete your payment.",
                "transactionId", saved.getTransactionId(),
                "amount",        saved.getAmount(),
                "paymentMethod", saved.getPaymentMethod().name(),
                "status",        saved.getStatus().name()
        ));
    }

    // --------------------------------------------------------
    // POST /api/payments/confirm  — simulate payment confirmation
    // In production: this is called by payment gateway webhook
    // --------------------------------------------------------
    @PostMapping("/confirm")
    public ResponseEntity<?> confirmPayment(@RequestBody Map<String, String> req) {
        String transactionId = req.get("transactionId");
        String statusStr     = req.get("status"); // SUCCESS or FAILED

        Payment payment = paymentRepository.findByTransactionId(transactionId)
                .orElseThrow(() -> new RuntimeException("Transaction not found"));

        Payment.PaymentStatus newStatus = Payment.PaymentStatus.valueOf(statusStr);
        payment.setStatus(newStatus);

        if (newStatus == Payment.PaymentStatus.SUCCESS) {
            payment.setPaidAt(LocalDateTime.now());
            payment.setGatewayResponse("Payment successful via mock gateway");

            // Confirm the booking
            Booking booking = payment.getBooking();
            booking.setStatus(Booking.BookingStatus.CONFIRMED);
            bookingRepository.save(booking);
        } else {
            payment.setGatewayResponse("Payment failed via mock gateway");
        }

        paymentRepository.save(payment);

        return ResponseEntity.ok(Map.of(
                "message",       "Payment " + newStatus.name().toLowerCase(),
                "transactionId", payment.getTransactionId(),
                "status",        payment.getStatus().name(),
                "bookingStatus", payment.getBooking().getStatus().name()
        ));
    }

    // --------------------------------------------------------
    // GET /api/payments/{transactionId}  — check payment status
    // --------------------------------------------------------
    @GetMapping("/{transactionId}")
    public ResponseEntity<?> getPaymentStatus(@PathVariable String transactionId,
                                               Authentication authentication) {
        Payment payment = paymentRepository.findByTransactionId(transactionId)
                .orElseThrow(() -> new RuntimeException("Transaction not found"));

        String email = authentication.getName();
        boolean isAdmin = authentication.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));

        if (!isAdmin && !payment.getBooking().getUser().getEmail().equals(email)) {
            return ResponseEntity.status(403).body(Map.of("message", "Access denied"));
        }

        return ResponseEntity.ok(Map.of(
                "transactionId",    payment.getTransactionId(),
                "amount",           payment.getAmount(),
                "paymentMethod",    payment.getPaymentMethod().name(),
                "status",           payment.getStatus().name(),
                "bookingReference", payment.getBooking().getBookingReference(),
                "paidAt",           payment.getPaidAt() != null ? payment.getPaidAt().toString() : "N/A"
        ));
    }

    // --------------------------------------------------------
    // POST /api/payments/{transactionId}/refund  — request refund
    // --------------------------------------------------------
    @PostMapping("/{transactionId}/refund")
    public ResponseEntity<?> requestRefund(@PathVariable String transactionId,
                                            Authentication authentication) {
        Payment payment = paymentRepository.findByTransactionId(transactionId)
                .orElseThrow(() -> new RuntimeException("Transaction not found"));

        String email = authentication.getName();
        if (!payment.getBooking().getUser().getEmail().equals(email)) {
            return ResponseEntity.status(403).body(Map.of("message", "Access denied"));
        }

        if (payment.getStatus() != Payment.PaymentStatus.SUCCESS) {
            return ResponseEntity.badRequest().body(Map.of(
                    "message", "Only successful payments can be refunded"
            ));
        }

        payment.setStatus(Payment.PaymentStatus.REFUNDED);
        payment.setGatewayResponse("Refund processed via mock gateway");
        paymentRepository.save(payment);

        // Cancel the booking too
        Booking booking = payment.getBooking();
        booking.setStatus(Booking.BookingStatus.CANCELLED);
        bookingRepository.save(booking);

        return ResponseEntity.ok(Map.of(
                "message",       "Refund processed successfully",
                "transactionId", payment.getTransactionId(),
                "amount",        payment.getAmount()
        ));
    }

    // --------------------------------------------------------
    // GET /api/payments/booking/{bookingId}  — payment by booking
    // --------------------------------------------------------
    @GetMapping("/booking/{bookingId}")
    public ResponseEntity<?> getPaymentByBooking(@PathVariable Long bookingId,
                                                  Authentication authentication) {
        return paymentRepository.findByBookingId(bookingId)
                .<ResponseEntity<?>>map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }
}
