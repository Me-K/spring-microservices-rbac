package com.ms_proximity_detection.ms_proximity_detection;

public record UserLocationUpdatedEvent(
        String userId,
        double latitude,
        double longitude,
        String timestamp
) {}
