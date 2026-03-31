package com.busbooking.repository;

import com.busbooking.entity.Booking;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public interface BookingRepository extends JpaRepository<Booking, Long> {

    List<Booking> findByUserId(Long userId);

    Optional<Booking> findByBookingReference(String bookingReference);

    List<Booking> findByStatus(Booking.BookingStatus status);

    List<Booking> findByRouteIdAndTravelDate(Long routeId, LocalDate travelDate);

    @Query("SELECT b.seatNumbers FROM Booking b WHERE b.route.id = :routeId " +
           "AND b.travelDate = :date AND b.status != 'CANCELLED'")
    List<Integer> findBookedSeatsByRouteAndDate(@Param("routeId") Long routeId,
                                                 @Param("date") LocalDate date);

    long countByStatus(Booking.BookingStatus status);
}
