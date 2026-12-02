package com.college.ctms.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

@Entity(name = "BusRouteBus")
@Table(name = "buses")
@Getter
@Setter
public class Bus {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "bus_number", nullable = false, unique = true)
    private String busNumber;

    @Column(name = "registration_plate", nullable = false, unique = true)
    private String registrationPlate;

    @Column(nullable = false)
    private Integer capacity;

    @Column(name = "assigned_driver_id")
    private Long assignedDriverId;
}
