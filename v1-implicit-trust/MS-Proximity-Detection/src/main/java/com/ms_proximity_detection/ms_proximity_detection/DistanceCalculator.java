package com.ms_proximity_detection.ms_proximity_detection;

import org.springframework.stereotype.Component;

@Component
public class DistanceCalculator {
    private static final double EARTH_RADIUS_METERS = 6_371_000.0;

    public double distanceMeters(LocationPoint a, LocationPoint b) {
        double lat1 = Math.toRadians(a.latitude());
        double lat2 = Math.toRadians(b.latitude());
        double deltaLat = lat2 - lat1;
        double deltaLon = Math.toRadians(b.longitude() - a.longitude());

        double sinLat = Math.sin(deltaLat / 2.0);
        double sinLon = Math.sin(deltaLon / 2.0);

        double h = sinLat * sinLat
                + Math.cos(lat1) * Math.cos(lat2) * sinLon * sinLon;
        double c = 2.0 * Math.atan2(Math.sqrt(h), Math.sqrt(1.0 - h));

        return EARTH_RADIUS_METERS * c;
    }
}
