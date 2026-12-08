package com.ms_notification.ms_notification;

public record ProximityViolationEvent(
        String userId,
        String otherUserId,
        double distance,
        double threshold,
        String timestamp
) {}
