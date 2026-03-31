package com.busbooking.controller;

import com.busbooking.entity.*;
import com.busbooking.repository.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.*;

/**
 * BOOKING MODULE
 * Assigned to: Team Member 3
 * Base URL: /api/bookings
 * Handles: Create booking, view bookings, cancel booking
 */
@RestController
@RequestMapping("/api/bookings")
@CrossOrigin(origins = "*")
public class BookingController {

    @Autowired private BookingRepository bookingRepository;
    @Autowired private RouteRepository   routeRepository;
    @Autowired private UserRepository    userRepository;

    // --------------------------------------------------------
    // POST /api/bookings  — create a new booking
    // --------------------------------------------------------
    @PostMapping
    public ResponseEntity<?> createBooking(@RequestBody Map<String, Object> req,
                                            Authentication authentication) {
        String email = authentication.getName();
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("User not found"));

        Long routeId   = Long.valueOf(req.get("routeId").toString());
        String dateStr = (String) req.get("travelDate");
        @SuppressWarnings("unchecked")
        List<Integer> seatNumbers = (List<Integer>) req.get("seatNumbers");

        Route route = routeRepository.findById(routeId)
                .orElseThrow(() -> new RuntimeException("Route not found"));

        LocalDate travelDate = LocalDate.parse(dateStr);

        // Check seat availability
        List<Integer> bookedSeats = bookingRepository
                .findBookedSeatsByRouteAndDate(routeId, travelDate);

        List<Integer> alreadyBooked = seatNumbers.stream()
                .filter(bookedSeats::contains)
                .toList();

        if (!alreadyBooked.isEmpty()) {
            return ResponseEntity.badRequest().body(Map.of(
                    "message", "Seats already booked: " + alreadyBooked
            ));
        }

        // Calculate total amount
        double totalAmount = route.getBaseFare() * seatNumbers.size();

        // Generate booking reference
        String bookingRef = "BUS-" + System.currentTimeMillis();

        Booking booking = Booking.builder()
                .bookingReference(bookingRef)
                .user(user)
                .route(route)
                .travelDate(travelDate)
                .seatNumbers(seatNumbers)
                .totalAmount(totalAmount)
                .status(Booking.BookingStatus.PENDING)
                .build();

        Booking saved = bookingRepository.save(booking);

        return ResponseEntity.ok(Map.of(
                "message",          "Booking created. Please complete payment.",
                "bookingId",        saved.getId(),
                "bookingReference", saved.getBookingReference(),
                "totalAmount",      saved.getTotalAmount(),
                "status",           saved.getStatus().name()
        ));
    }

    // --------------------------------------------------------
    // GET /api/bookings/my  — all bookings for logged-in user
    // --------------------------------------------------------
    @GetMapping("/my")
    public ResponseEntity<?> getMyBookings(Authentication authentication) {
        String email = authentication.getName();
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("User not found"));

        List<Booking> bookings = bookingRepository.findByUserId(user.getId());
        return ResponseEntity.ok(bookings);
    }

    // --------------------------------------------------------
    // GET /api/bookings/{id}  — single booking detail
    // --------------------------------------------------------
    @GetMapping("/{id}")
    public ResponseEntity<?> getBookingById(@PathVariable Long id,
                                             Authentication authentication) {
        Booking booking = bookingRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Booking not found"));

        // Users can only see their own bookings
        String email = authentication.getName();
        boolean isAdmin = authentication.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));

        if (!isAdmin && !booking.getUser().getEmail().equals(email)) {
            return ResponseEntity.status(403).body(Map.of("message", "Access denied"));
        }

        return ResponseEntity.ok(booking);
    }

    // --------------------------------------------------------
    // GET /api/bookings/ref/{ref}  — find by booking reference
    // --------------------------------------------------------
    @GetMapping("/ref/{ref}")
    public ResponseEntity<?> getByReference(@PathVariable String ref) {
        return bookingRepository.findByBookingReference(ref)
                .<ResponseEntity<?>>map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    // --------------------------------------------------------
    // PUT /api/bookings/{id}/cancel  — cancel a booking
    // --------------------------------------------------------
    @PutMapping("/{id}/cancel")
    public ResponseEntity<?> cancelBooking(@PathVariable Long id,
                                            Authentication authentication) {
        Booking booking = bookingRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Booking not found"));

        String email = authentication.getName();
        if (!booking.getUser().getEmail().equals(email)) {
            return ResponseEntity.status(403).body(Map.of("message", "Access denied"));
        }

        if (booking.getStatus() == Booking.BookingStatus.CANCELLED) {
            return ResponseEntity.badRequest().body(Map.of("message", "Booking already cancelled"));
        }

        if (booking.getStatus() == Booking.BookingStatus.COMPLETED) {
            return ResponseEntity.badRequest().body(Map.of("message", "Cannot cancel completed booking"));
        }

        booking.setStatus(Booking.BookingStatus.CANCELLED);
        bookingRepository.save(booking);

        return ResponseEntity.ok(Map.of(
                "message", "Booking cancelled successfully. Refund will be processed.",
                "bookingReference", booking.getBookingReference()
        ));
    }
}
