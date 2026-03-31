package com.busbooking.controller;

import com.busbooking.entity.Bus;
import com.busbooking.entity.Route;
import com.busbooking.repository.BookingRepository;
import com.busbooking.repository.BusRepository;
import com.busbooking.repository.RouteRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

/**
 * BUS & ROUTE MODULE
 * Assigned to: Team Member 2
 * Base URL: /api/buses  and  /api/routes
 * Public: search routes, view buses
 */
@RestController
@CrossOrigin(origins = "*")
public class BusRouteController {

    @Autowired private BusRepository     busRepository;
    @Autowired private RouteRepository   routeRepository;
    @Autowired private BookingRepository bookingRepository;

    // ============================================================
    // BUS ENDPOINTS
    // ============================================================

    /** GET /api/buses  — list all active buses */
    @GetMapping("/api/buses")
    public ResponseEntity<List<Bus>> getAllActiveBuses() {
        return ResponseEntity.ok(busRepository.findByActive(true));
    }

    /** GET /api/buses/{id} */
    @GetMapping("/api/buses/{id}")
    public ResponseEntity<?> getBusById(@PathVariable Long id) {
        return busRepository.findById(id)
                .<ResponseEntity<?>>map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    // ============================================================
    // ROUTE ENDPOINTS
    // ============================================================

    /** GET /api/routes  — list all active routes */
    @GetMapping("/api/routes")
    public ResponseEntity<List<Route>> getAllActiveRoutes() {
        return ResponseEntity.ok(routeRepository.findByActive(true));
    }

    /** GET /api/routes/{id} */
    @GetMapping("/api/routes/{id}")
    public ResponseEntity<?> getRouteById(@PathVariable Long id) {
        return routeRepository.findById(id)
                .<ResponseEntity<?>>map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    /**
     * GET /api/routes/search?source=Chennai&destination=Bangalore&date=2024-12-25
     * Search available routes + seat availability
     */
    @GetMapping("/api/routes/search")
    public ResponseEntity<?> searchRoutes(
            @RequestParam String source,
            @RequestParam String destination,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {

        List<Route> routes = routeRepository
                .findBySourceAndDestinationAndActive(source, destination, true);

        List<Map<String, Object>> result = routes.stream().map(route -> {
            List<Integer> bookedSeats = bookingRepository
                    .findBookedSeatsByRouteAndDate(route.getId(), date);

            int totalSeats     = route.getBus().getTotalSeats();
            int availableSeats = totalSeats - bookedSeats.size();

            List<Integer> allSeats = IntStream.rangeClosed(1, totalSeats)
                    .boxed().collect(Collectors.toList());

            List<Integer> availableSeatNumbers = allSeats.stream()
                    .filter(s -> !bookedSeats.contains(s))
                    .collect(Collectors.toList());

            return Map.of(
                    "routeId",              route.getId(),
                    "source",               route.getSource(),
                    "destination",          route.getDestination(),
                    "departureTime",        route.getDepartureTime().toString(),
                    "arrivalTime",          route.getArrivalTime().toString(),
                    "baseFare",             route.getBaseFare(),
                    "busName",              route.getBus().getBusName(),
                    "busType",              route.getBus().getBusType().name(),
                    "availableSeats",       availableSeats,
                    "availableSeatNumbers", availableSeatNumbers
            );
        }).collect(Collectors.toList());

        return ResponseEntity.ok(result);
    }
}
