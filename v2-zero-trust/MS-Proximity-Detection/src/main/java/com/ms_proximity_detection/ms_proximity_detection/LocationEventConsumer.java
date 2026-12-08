package com.ms_proximity_detection.ms_proximity_detection;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class LocationEventConsumer {
    private static final Logger logger = LoggerFactory.getLogger(LocationEventConsumer.class);
    private static final String VIOLATION_TOPIC = "proximity.violation.detected";

    private final ObjectMapper objectMapper;
    private final ProximityRulesService rulesService;
    private final DistanceCalculator distanceCalculator;
    private final KafkaTemplate<String, String> kafkaTemplate;
    private final Map<String, LocationPoint> lastKnownLocations = new ConcurrentHashMap<>();

    public LocationEventConsumer(ObjectMapper objectMapper,
                                 ProximityRulesService rulesService,
                                 DistanceCalculator distanceCalculator,
                                 KafkaTemplate<String, String> kafkaTemplate) {
        this.objectMapper = objectMapper;
        this.rulesService = rulesService;
        this.distanceCalculator = distanceCalculator;
        this.kafkaTemplate = kafkaTemplate;
    }

    @KafkaListener(topics = "user.location.updated", groupId = "ms-proximity-detection")
    public void handleLocationUpdate(String payload) {
        try {
            UserLocationUpdatedEvent event = objectMapper.readValue(payload, UserLocationUpdatedEvent.class);
            LocationPoint current = new LocationPoint(event.latitude(), event.longitude(), event.timestamp());
            lastKnownLocations.put(event.userId(), current);

            Set<String> restrictedUsers = rulesService.getRestrictedUsers(event.userId());
            if (restrictedUsers.isEmpty()) {
                return;
            }

            for (String otherUserId : restrictedUsers) {
                LocationPoint other = lastKnownLocations.get(otherUserId);
                if (other == null) {
                    continue;
                }
                Double threshold = rulesService.getThreshold(event.userId(), otherUserId);
                if (threshold == null) {
                    continue;
                }
                double distance = distanceCalculator.distanceMeters(current, other);
                if (distance < threshold) {
                    ProximityViolationEvent violation = new ProximityViolationEvent(
                            event.userId(),
                            otherUserId,
                            distance,
                            threshold,
                            Instant.now().toString()
                    );
                    String message = objectMapper.writeValueAsString(violation);
                    kafkaTemplate.send(VIOLATION_TOPIC, event.userId(), message);
                }
            }
        } catch (Exception e) {
            logger.warn("Failed to process location update", e);
        }
    }
}
