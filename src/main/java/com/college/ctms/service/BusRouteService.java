package com.college.ctms.service;

import com.college.ctms.dto.BusRoutesResponse;
import com.college.ctms.dto.BusRoutesResponse.RouteDto;
import com.college.ctms.dto.BusRoutesResponse.StopDto;
import com.college.ctms.entity.Bus;
import com.college.ctms.entity.Route;
import com.college.ctms.entity.RouteStop;
import com.college.ctms.repository.BusRepository;
import com.college.ctms.repository.BusRouteRepository;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class BusRouteService {

    private final BusRepository busRepository;
    private final BusRouteRepository routeRepository;

    public BusRouteService(BusRepository busRepository, BusRouteRepository routeRepository) {
        this.busRepository = busRepository;
        this.routeRepository = routeRepository;
    }

    @Transactional(readOnly = true)
    public BusRoutesResponse getRoutesByBusNumber(String busNumber) {
        Bus bus = busRepository.findByBusNumber(busNumber)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Bus not found: " + busNumber));

        List<RouteDto> routes = routeRepository.findByBus_BusNumberAndActiveTrue(busNumber)
                .stream()
                .map(this::toRouteDto)
                .toList();

        return new BusRoutesResponse(
                bus.getBusNumber(),
                bus.getRegistrationPlate(),
                bus.getCapacity(),
                routes);
    }

    private RouteDto toRouteDto(Route route) {
        List<StopDto> stops = route.getStops().stream()
                .map(this::toStopDto)
                .toList();
        return new RouteDto(route.getId(), route.getRouteCode(), route.getRouteName(), stops);
    }

    private StopDto toStopDto(RouteStop stop) {
        return new StopDto(
                stop.getStopOrder(),
                stop.getStopName(),
                stop.getLatitude(),
                stop.getLongitude(),
                stop.getScheduledTime());
    }
}
