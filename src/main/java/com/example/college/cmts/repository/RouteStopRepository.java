package com.example.college.cmts.repository;

import com.example.college.cmts.entity.RouteStop;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface RouteStopRepository extends JpaRepository<RouteStop, Long> {
    List<RouteStop> findByRouteIdOrderByScheduledTimeAscStopOrderAsc(Long routeId);
}