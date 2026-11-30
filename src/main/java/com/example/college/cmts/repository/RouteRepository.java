package com.example.college.cmts.repository;

import com.example.college.cmts.entity.Route;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface RouteRepository extends JpaRepository<Route, Long> {
    List<Route> findByActiveTrueOrderByRouteCodeAsc();
}