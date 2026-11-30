package com.example.college.cmts.entity;

import jakarta.persistence.*;
import java.time.LocalTime;

@Entity
@Table(name = "route_stops")
public class RouteStop {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "route_id", nullable = false)
    private Long routeId;

    @Column(name = "stop_name", nullable = false)
    private String stopName;

    @Column(name = "stop_order", nullable = false)
    private Integer stopOrder;

    @Column(nullable = false)
    private Double latitude;

    @Column(nullable = false)
    private Double longitude;

    @Column(name = "scheduled_time", nullable = false)
    private LocalTime scheduledTime;

    public Long getId() { return id; }
    public Long getRouteId() { return routeId; }
    public String getStopName() { return stopName; }
    public Integer getStopOrder() { return stopOrder; }
    public Double getLatitude() { return latitude; }
    public Double getLongitude() { return longitude; }
    public LocalTime getScheduledTime() { return scheduledTime; }
}