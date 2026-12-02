package com.college.ctms.controller;

import com.college.ctms.dto.BusRoutesResponse;
import com.college.ctms.service.BusRouteService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/buses")
public class BusRouteController {

    private final BusRouteService busRouteService;

    public BusRouteController(BusRouteService busRouteService) {
        this.busRouteService = busRouteService;
    }

    @GetMapping("/{busNumber}/routes")
    public BusRoutesResponse getRoutesByBusNumber(@PathVariable String busNumber) {
        return busRouteService.getRoutesByBusNumber(busNumber);
    }
}
