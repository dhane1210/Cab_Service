package com.CabService.CabService.service;

import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.web.client.RestTemplateBuilder;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.server.ResponseStatusException;

import java.time.Duration;

import static org.springframework.http.HttpStatus.*;

@Service
public class RoutingService {
    public record Point(Double latitude, Double longitude) {}
    public record Route(double distanceKm, double durationSeconds, JsonNode geometry) {}

    private final RestTemplate client;
    private final String baseUrl;

    public RoutingService(RestTemplateBuilder builder, @Value("${app.routing.url}") String baseUrl) {
        this.client = builder.setConnectTimeout(Duration.ofSeconds(3)).setReadTimeout(Duration.ofSeconds(5)).build();
        this.baseUrl = baseUrl;
    }

    public Route route(Point pickup, Point dropoff) {
        if (pickup == null || dropoff == null ||
                !TripTrackingService.validCoordinates(pickup.latitude(), pickup.longitude()) ||
                !TripTrackingService.validCoordinates(dropoff.latitude(), dropoff.longitude()) ||
                pickup.equals(dropoff)) {
            throw new ResponseStatusException(BAD_REQUEST, "Choose two different valid map points");
        }
        try {
            String coordinates = pickup.longitude() + "," + pickup.latitude() + ";"
                    + dropoff.longitude() + "," + dropoff.latitude();
            JsonNode result = client.getForObject(baseUrl + "/route/v1/driving/{coordinates}?overview=simplified&geometries=geojson",
                    JsonNode.class, coordinates);
            JsonNode route = result == null ? null : result.path("routes").path(0);
            if (route == null || route.path("distance").asDouble() <= 0) {
                throw new ResponseStatusException(UNPROCESSABLE_ENTITY, "No driving route found");
            }
            return new Route(route.path("distance").asDouble() / 1000, route.path("duration").asDouble(), route.path("geometry"));
        } catch (org.springframework.web.client.HttpClientErrorException ex) {
            throw new ResponseStatusException(UNPROCESSABLE_ENTITY, "No driving route found");
        } catch (RestClientException ex) {
            throw new ResponseStatusException(SERVICE_UNAVAILABLE, "Routing is unavailable. Start OSRM or enter distance manually.");
        }
    }
}
