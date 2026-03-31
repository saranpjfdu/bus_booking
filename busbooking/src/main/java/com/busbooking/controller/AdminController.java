package com.busbooking.controller;

import com.busbooking.entity.*;
import com.busbooking.repository.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * ADMIN MODULE
 * Assigned to: Team Member 1 (same as Auth)
 * Base URL: /api/admin
 * All endpoints require ROLE_ADMIN
 */
@RestController
@RequestMapping("/api/admin")
@CrossOrigin(origins = "*")
@PreAuthorize("hasAuthority('ROLE_ADMIN')")
public class AdminController {

    @Autowired private UserRepository    userRepository;
    @Autowired private BusRepository     busRepository;
    @Autowired private RouteRepository   routeRepository;
    @Autowired private BookingRepository bookingRepository;
    @Autowired private PaymentRepository paymentRepository;
    @Autowired private PasswordEncoder   passwordEncoder;

    // ============================================================
    // DASHBOARD STATS
    // ============================================================

    /** GET /api/admin/dashboard */
    @GetMapping("/dashboard")
    public ResponseEntity<?> getDashboardStats() {
        long totalUsers    = userRepository.count();
        long totalBuses    = busRepository.count();
        long totalRoutes   = routeRepository.count();
        long totalBookings = bookingRepository.count();
        long confirmedBookings = bookingRepository.countByStatus(Booking.BookingStatus.CONFIRMED);
        long cancelledBookings = bookingRepository.countByStatus(Booking.BookingStatus.CANCELLED);

        return ResponseEntity.ok(Map.of(
                "totalUsers",        totalUsers,
                "totalBuses",        totalBuses,
                "totalRoutes",       totalRoutes,
                "totalBookings",     totalBookings,
                "confirmedBookings", confirmedBookings,
                "cancelledBookings", cancelledBookings
        ));
    }

    // ============================================================
    // USER MANAGEMENT
    // ============================================================

    /** GET /api/admin/users */
    @GetMapping("/users")
    public ResponseEntity<List<User>> getAllUsers() {
        return ResponseEntity.ok(userRepository.findAll());
    }

    /** GET /api/admin/users/{id} */
    @GetMapping("/users/{id}")
    public ResponseEntity<?> getUserById(@PathVariable Long id) {
        return userRepository.findById(id)
                .<ResponseEntity<?>>map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    /** PUT /api/admin/users/{id}/toggle-status */
    @PutMapping("/users/{id}/toggle-status")
    public ResponseEntity<?> toggleUserStatus(@PathVariable Long id) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("User not found"));
        user.setActive(!user.isActive());
        userRepository.save(user);
        return ResponseEntity.ok(Map.of(
                "message", "User status updated",
                "active", user.isActive()
        ));
    }

    /** DELETE /api/admin/users/{id} */
    @DeleteMapping("/users/{id}")
    public ResponseEntity<?> deleteUser(@PathVariable Long id) {
        userRepository.deleteById(id);
        return ResponseEntity.ok(Map.of("message", "User deleted successfully"));
    }

    // ============================================================
    // BUS MANAGEMENT
    // ============================================================

    /** GET /api/admin/buses */
    @GetMapping("/buses")
    public ResponseEntity<List<Bus>> getAllBuses() {
        return ResponseEntity.ok(busRepository.findAll());
    }

    /** POST /api/admin/buses */
    @PostMapping("/buses")
    public ResponseEntity<?> addBus(@RequestBody Map<String, Object> req) {
        String busNumber = (String) req.get("busNumber");

        if (busRepository.existsByBusNumber(busNumber)) {
            return ResponseEntity.badRequest().body(Map.of("message", "Bus number already exists"));
        }

        Bus bus = Bus.builder()
                .busNumber(busNumber)
                .busName((String) req.get("busName"))
                .busType(Bus.BusType.valueOf((String) req.get("busType")))
                .totalSeats((Integer) req.get("totalSeats"))
                .active(true)
                .build();

        return ResponseEntity.ok(busRepository.save(bus));
    }

    /** PUT /api/admin/buses/{id} */
    @PutMapping("/buses/{id}")
    public ResponseEntity<?> updateBus(@PathVariable Long id, @RequestBody Map<String, Object> req) {
        Bus bus = busRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Bus not found"));

        if (req.containsKey("busName"))   bus.setBusName((String) req.get("busName"));
        if (req.containsKey("busType"))   bus.setBusType(Bus.BusType.valueOf((String) req.get("busType")));
        if (req.containsKey("totalSeats")) bus.setTotalSeats((Integer) req.get("totalSeats"));
        if (req.containsKey("active"))    bus.setActive((Boolean) req.get("active"));

        return ResponseEntity.ok(busRepository.save(bus));
    }

    /** DELETE /api/admin/buses/{id} */
    @DeleteMapping("/buses/{id}")
    public ResponseEntity<?> deleteBus(@PathVariable Long id) {
        busRepository.deleteById(id);
        return ResponseEntity.ok(Map.of("message", "Bus deleted successfully"));
    }

    // ============================================================
    // ROUTE MANAGEMENT
    // ============================================================

    /** GET /api/admin/routes */
    @GetMapping("/routes")
    public ResponseEntity<List<Route>> getAllRoutes() {
        return ResponseEntity.ok(routeRepository.findAll());
    }

    /** POST /api/admin/routes */
    @PostMapping("/routes")
    public ResponseEntity<?> addRoute(@RequestBody Map<String, Object> req) {
        Long busId = Long.valueOf(req.get("busId").toString());
        Bus bus = busRepository.findById(busId)
                .orElseThrow(() -> new RuntimeException("Bus not found"));

        Route route = Route.builder()
                .source((String) req.get("source"))
                .destination((String) req.get("destination"))
                .distanceKm(Double.valueOf(req.get("distanceKm").toString()))
                .departureTime(java.time.LocalTime.parse((String) req.get("departureTime")))
                .arrivalTime(java.time.LocalTime.parse((String) req.get("arrivalTime")))
                .baseFare(Double.valueOf(req.get("baseFare").toString()))
                .bus(bus)
                .active(true)
                .build();

        return ResponseEntity.ok(routeRepository.save(route));
    }

    /** PUT /api/admin/routes/{id} */
    @PutMapping("/routes/{id}")
    public ResponseEntity<?> updateRoute(@PathVariable Long id, @RequestBody Map<String, Object> req) {
        Route route = routeRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Route not found"));

        if (req.containsKey("baseFare"))      route.setBaseFare(Double.valueOf(req.get("baseFare").toString()));
        if (req.containsKey("departureTime")) route.setDepartureTime(java.time.LocalTime.parse((String) req.get("departureTime")));
        if (req.containsKey("arrivalTime"))   route.setArrivalTime(java.time.LocalTime.parse((String) req.get("arrivalTime")));
        if (req.containsKey("active"))        route.setActive((Boolean) req.get("active"));

        return ResponseEntity.ok(routeRepository.save(route));
    }

    /** DELETE /api/admin/routes/{id} */
    @DeleteMapping("/routes/{id}")
    public ResponseEntity<?> deleteRoute(@PathVariable Long id) {
        routeRepository.deleteById(id);
        return ResponseEntity.ok(Map.of("message", "Route deleted successfully"));
    }

    // ============================================================
    // BOOKING OVERVIEW (Admin view)
    // ============================================================

    /** GET /api/admin/bookings */
    @GetMapping("/bookings")
    public ResponseEntity<List<Booking>> getAllBookings() {
        return ResponseEntity.ok(bookingRepository.findAll());
    }

    /** PUT /api/admin/bookings/{id}/cancel */
    @PutMapping("/bookings/{id}/cancel")
    public ResponseEntity<?> cancelBooking(@PathVariable Long id) {
        Booking booking = bookingRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Booking not found"));
        booking.setStatus(Booking.BookingStatus.CANCELLED);
        bookingRepository.save(booking);
        return ResponseEntity.ok(Map.of("message", "Booking cancelled by admin"));
    }
}
