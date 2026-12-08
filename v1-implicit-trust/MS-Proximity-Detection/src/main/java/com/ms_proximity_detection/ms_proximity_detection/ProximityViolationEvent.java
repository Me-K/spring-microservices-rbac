package com.ms_proximity_detection.ms_proximity_detection;

public record ProximityViolationEvent(
        String userId,
        String otherUserId,
        double distance,
        double threshold,
        String timestamp
) {}
