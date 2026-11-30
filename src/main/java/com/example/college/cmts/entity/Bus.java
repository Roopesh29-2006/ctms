package com.example.college.cmts.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "buses")
public class Bus {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "bus_number", nullable = false)
    private String busNumber;

    @Column(name = "registration_plate", nullable = false)
    private String registrationPlate;

    @Column(nullable = false)
    private Integer capacity;

    public Long getId() { return id; }
    public String getBusNumber() { return busNumber; }
    public String getRegistrationPlate() { return registrationPlate; }
    public Integer getCapacity() { return capacity; }
}