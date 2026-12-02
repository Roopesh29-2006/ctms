package com.college.ctms.repository;

import com.college.ctms.entity.Route;
import java.util.List;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BusRouteRepository extends JpaRepository<Route, Long> {

    @EntityGraph(attributePaths = "stops")
    List<Route> findByBus_BusNumberAndActiveTrue(String busNumber);
}
