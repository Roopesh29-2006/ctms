package com.example.college.cmts.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "trips")
public class Trip {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "bus_id", nullable = false)
    private Bus bus;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "driver_id", nullable = false)
    private Driver driver;

    @Column(name = "route_id", nullable = false)
    private Long routeId;

    @Column(nullable = false)
    private String status;

    @Column(name = "gps_enabled", nullable = false)
    private Boolean gpsEnabled;

    @Column(name = "started_at", nullable = false)
    private LocalDateTime startedAt;

    @Column(name = "ended_at")
    private LocalDateTime endedAt;

    public Long getId() { return id; }
    public Bus getBus() { return bus; }
    public Driver getDriver() { return driver; }
    public Long getRouteId() { return routeId; }
    public String getStatus() { return status; }
    public Boolean getGpsEnabled() { return gpsEnabled; }
    public LocalDateTime getStartedAt() { return startedAt; }
    public LocalDateTime getEndedAt() { return endedAt; }
}