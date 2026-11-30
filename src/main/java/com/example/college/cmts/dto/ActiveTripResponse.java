package com.example.college.cmts.dto;

import java.time.LocalDateTime;

public record ActiveTripResponse(
    Long tripId,
    String status,
    Boolean gpsEnabled,
    LocalDateTime startedAt,
    String busNumber,
    String registrationPlate,
    Integer capacity,
    String driverName,
    String driverPhone
) {}