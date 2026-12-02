package com.college.ctms.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.college.ctms.dto.BusRoutesResponse;
import com.college.ctms.entity.Bus;
import com.college.ctms.entity.Route;
import com.college.ctms.entity.RouteStop;
import com.college.ctms.repository.BusRepository;
import com.college.ctms.repository.BusRouteRepository;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

class BusRouteServiceTest {

    @Test
    void mapsBusActiveRoutesAndStops() {
        BusRepository busRepository = mock(BusRepository.class);
        BusRouteRepository routeRepository = mock(BusRouteRepository.class);
        BusRouteService service = new BusRouteService(busRepository, routeRepository);

        Bus bus = new Bus();
        bus.setBusNumber("4");
        bus.setRegistrationPlate("TN.08.BA.2345");
        bus.setCapacity(44);

        RouteStop stop = new RouteStop();
        stop.setStopOrder(1);
        stop.setStopName("Egmore");
        stop.setLatitude(13.0732);
        stop.setLongitude(80.2609);
        stop.setScheduledTime(LocalTime.of(7, 0));

        Route route = new Route();
        route.setId(1L);
        route.setRouteCode("4");
        route.setRouteName("Egmore");
        route.setStops(List.of(stop));

        when(busRepository.findByBusNumber("4")).thenReturn(Optional.of(bus));
        when(routeRepository.findByBus_BusNumberAndActiveTrue("4")).thenReturn(List.of(route));

        BusRoutesResponse response = service.getRoutesByBusNumber("4");

        assertEquals("4", response.busNumber());
        assertEquals("TN.08.BA.2345", response.registrationPlate());
        assertEquals(44, response.capacity());
        assertEquals(1, response.routes().size());
        assertEquals(1L, response.routes().get(0).id());
        assertEquals(1, response.routes().get(0).stops().get(0).stopOrder());
        assertEquals("Egmore", response.routes().get(0).stops().get(0).stopName());
        assertEquals(LocalTime.of(7, 0), response.routes().get(0).stops().get(0).scheduledTime());
    }

    @Test
    void throwsNotFoundWhenBusDoesNotExist() {
        BusRepository busRepository = mock(BusRepository.class);
        BusRouteRepository routeRepository = mock(BusRouteRepository.class);
        BusRouteService service = new BusRouteService(busRepository, routeRepository);

        when(busRepository.findByBusNumber("missing")).thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.getRoutesByBusNumber("missing"));

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
        assertEquals("Bus not found: missing", exception.getReason());
    }
}
