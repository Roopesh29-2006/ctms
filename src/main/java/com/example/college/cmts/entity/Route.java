package com.example.college.cmts.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "routes")
public class Route {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "route_code", nullable = false, unique = true)
    private String routeCode;

    @Column(name = "route_name", nullable = false)
    private String routeName;

    @Column(nullable = false)
    private Boolean active;

    public Long getId() { return id; }
    public String getRouteCode() { return routeCode; }
    public String getRouteName() { return routeName; }
    public Boolean getActive() { return active; }
}