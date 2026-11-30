package com.example.college.cmts.controller;

import com.example.college.cmts.dto.ActiveTripResponse;
import com.example.college.cmts.entity.Route;
import com.example.college.cmts.entity.RouteStop;
import com.example.college.cmts.repository.RouteRepository;
import com.example.college.cmts.repository.RouteStopRepository;
import com.example.college.cmts.repository.TripRepository;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/routes")
@CrossOrigin(origins = "*")
public class RouteController {

    private final RouteRepository routeRepository;
    private final RouteStopRepository routeStopRepository;
    private final TripRepository tripRepository;

    public RouteController(
        RouteRepository routeRepository,
        RouteStopRepository routeStopRepository,
        TripRepository tripRepository
    ) {
        this.routeRepository = routeRepository;
        this.routeStopRepository = routeStopRepository;
        this.tripRepository = tripRepository;
    }

    @GetMapping
    public List<Route> getActiveRoutes() {
        return routeRepository.findByActiveTrueOrderByRouteCodeAsc();
    }

    @GetMapping("/{routeId}/stops")
    public List<RouteStop> getStopsByRoute(@PathVariable Long routeId) {
        return routeStopRepository.findByRouteIdOrderByScheduledTimeAscStopOrderAsc(routeId);
    }

    @GetMapping("/{routeId}/trips/active")
    public List<ActiveTripResponse> getActiveTrips(@PathVariable Long routeId) {
        return tripRepository.findActiveTripsWithDetails(routeId).stream()
            .map(trip -> new ActiveTripResponse(
                trip.getId(),
                trip.getStatus(),
                trip.getGpsEnabled(),
                trip.getStartedAt(),
                trip.getBus().getBusNumber(),
                trip.getBus().getRegistrationPlate(),
                trip.getBus().getCapacity(),
                trip.getDriver().getFullName(),
                trip.getDriver().getPhoneNumber()
            ))
            .toList();
    }
}