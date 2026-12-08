package com.ms_location.ms_location;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestClient;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.stream.Collectors;

@RestController
public class LocationController {

    private final RestClient restClient;
    private final KafkaTemplate<String, String> kafkaTemplate;
    private final ObjectMapper objectMapper;
    private final CopyOnWriteArrayList<Location> locations = new CopyOnWriteArrayList<>();
    private static final String TOPIC = "user.location.updated";

    public LocationController(KafkaTemplate<String, String> kafkaTemplate, ObjectMapper objectMapper) {
        this.kafkaTemplate = kafkaTemplate;
        this.objectMapper = objectMapper;
        this.restClient = RestClient.builder()
                .baseUrl("http://api-gateway:8080")
                .build();
    }

    @GetMapping("/user/{id}")
    public List<Location> getLocationsByUser(@PathVariable Integer id,
                                             @RequestHeader("X-User-Role") String roleHeader,
                                             @RequestHeader("X-User-Id") String requesterId,
                                             @RequestHeader(HttpHeaders.AUTHORIZATION) String authorizationHeader) {

        requireAdminOrOwner(roleHeader, requesterId, id);
        assertUserExists(id, authorizationHeader);

        String userId = String.valueOf(id);
        return locations.stream()
                .filter(loc -> userId.equals(loc.getUserId()))
                .collect(Collectors.toList());
    }

    @GetMapping("/all")
    public List<Location> getAllLocations(@RequestHeader("X-User-Role") String roleHeader) {
        requireAdmin(roleHeader);
        return List.copyOf(locations);
    }

    @PostMapping("/add")
    @ResponseStatus(HttpStatus.CREATED)
    public Location addLocation(@RequestBody CreateLocationRequest req,
                                @RequestHeader("X-User-Role") String roleHeader,
                                @RequestHeader("X-User-Id") String requesterId,
                                @RequestHeader(HttpHeaders.AUTHORIZATION) String authorizationHeader) {

        if (req.userId() == null || req.latitude() == null || req.longitude() == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "userId, latitude and longitude are required"
            );
        }

        requireUserOrAdmin(roleHeader);
        enforceOwnerIfUser(roleHeader, requesterId, req.userId());
        assertUserExists(req.userId(), authorizationHeader);

        Location loc = new Location();
        loc.setLatitude(req.latitude().doubleValue());
        loc.setLongitude(req.longitude().doubleValue());
        loc.setAltitude(req.altitude() == null ? null : req.altitude().doubleValue());
        loc.setUserId(String.valueOf(req.userId()));
        loc.setTimestamp(Instant.now().toString());

        locations.add(loc);
        publishLocationEvent(loc);

        return loc;
    }

    private void assertUserExists(Integer userId, String authorizationHeader) {
        try {
            restClient.get()
                    .uri("/user/{id}", userId)
                    .header(HttpHeaders.AUTHORIZATION, authorizationHeader)
                    .retrieve()
                    .toBodilessEntity();
        } catch (Exception e) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "User does not exist or is inaccessible: " + userId
            );
        }
    }

    private void publishLocationEvent(Location loc) {
        try {
            UserLocationUpdatedEvent event = new UserLocationUpdatedEvent(
                    loc.getUserId(),
                    loc.getLatitude(),
                    loc.getLongitude(),
                    loc.getTimestamp()
            );
            String payload = objectMapper.writeValueAsString(event);
            kafkaTemplate.send(TOPIC, loc.getUserId(), payload);
        } catch (Exception e) {
            throw new ResponseStatusException(
                    HttpStatus.INTERNAL_SERVER_ERROR,
                    "Failed to publish location event"
            );
        }
    }

    private void requireAdmin(String roleHeader) {
        if (!"ADMIN".equals(normalizeRole(roleHeader))) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "ADMIN role required");
        }
    }

    private void requireUserOrAdmin(String roleHeader) {
        String role = normalizeRole(roleHeader);
        if (!"ADMIN".equals(role) && !"USER".equals(role)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "USER or ADMIN role required");
        }
    }

    private void requireAdminOrOwner(String roleHeader, String requesterId, Integer targetUserId) {
        String role = normalizeRole(roleHeader);
        if ("ADMIN".equals(role)) {
            return;
        }

        if ("USER".equals(role) && String.valueOf(targetUserId).equals(requesterId)) {
            return;
        }

        throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Access denied");
    }

    private void enforceOwnerIfUser(String roleHeader, String requesterId, Integer targetUserId) {
        String role = normalizeRole(roleHeader);
        if ("USER".equals(role) && !String.valueOf(targetUserId).equals(requesterId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "A USER can only add its own location");
        }
    }

    private String normalizeRole(String roleHeader) {
        if (roleHeader == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Missing role header");
        }
        return roleHeader.trim().toUpperCase(Locale.ROOT);
    }
}
