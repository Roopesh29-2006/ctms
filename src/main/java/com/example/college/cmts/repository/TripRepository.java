package com.example.college.cmts.repository;

import com.example.college.cmts.entity.Trip;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;

public interface TripRepository extends JpaRepository<Trip, Long> {

    @Query("""
        SELECT t FROM Trip t
        JOIN FETCH t.bus
        JOIN FETCH t.driver
        WHERE t.routeId = :routeId AND t.status = 'ACTIVE'
        ORDER BY t.startedAt DESC
    """)
    List<Trip> findActiveTripsWithDetails(@Param("routeId") Long routeId);
}