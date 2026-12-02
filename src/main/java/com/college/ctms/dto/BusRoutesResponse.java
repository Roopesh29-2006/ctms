package com.college.ctms.dto;

import java.time.LocalTime;
import java.util.List;

public record BusRoutesResponse(
        String busNumber,
        String registrationPlate,
        Integer capacity,
        List<RouteDto> routes) {

    public record RouteDto(
            Long id,
            String routeCode,
            String routeName,
            List<StopDto> stops) {
    }

    public record StopDto(
            Integer stopOrder,
            String stopName,
            Double latitude,
            Double longitude,
            LocalTime scheduledTime) {
    }
}
