package com.ms_location.ms_location;

public record UserLocationUpdatedEvent(
        String userId,
        double latitude,
        double longitude,
        String timestamp
) {}
