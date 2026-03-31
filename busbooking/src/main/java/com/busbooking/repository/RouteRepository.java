package com.busbooking.repository;

import com.busbooking.entity.Route;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public interface RouteRepository extends JpaRepository<Route, Long> {

    List<Route> findBySourceAndDestinationAndActive(String source, String destination, boolean active);

    List<Route> findByActive(boolean active);

    @Query("SELECT r FROM Route r WHERE LOWER(r.source) LIKE LOWER(CONCAT('%', :keyword, '%')) " +
           "OR LOWER(r.destination) LIKE LOWER(CONCAT('%', :keyword, '%'))")
    List<Route> searchRoutes(@Param("keyword") String keyword);

    List<Route> findByBusId(Long busId);
}
