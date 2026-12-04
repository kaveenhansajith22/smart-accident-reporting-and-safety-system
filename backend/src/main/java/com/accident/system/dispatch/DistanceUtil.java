package com.accident.system.dispatch;

/**
 * Calculates the straight-line distance between two GPS points.
 * Used by dispatch to find the nearest services to an accident.
 */
public final class DistanceUtil {

    // Average radius of the Earth. A constant, so we never type 6371 twice.
    private static final double EARTH_RADIUS_KM = 6371.0;

    // Private constructor: this class only has static methods,
    // so there is no reason to ever create an object of it.
    private DistanceUtil() {
    }

    /**
     * Haversine formula.
     * @return distance in kilometres between point 1 and point 2
     */
    public static double distanceKm(double lat1, double lon1,
                                    double lat2, double lon2) {
        // Maths functions need radians, but GPS gives degrees.
        double latDiff = Math.toRadians(lat2 - lat1);
        double lonDiff = Math.toRadians(lon2 - lon1);

        double lat1Rad = Math.toRadians(lat1);
        double lat2Rad = Math.toRadians(lat2);

        // "a" is the squared half-chord between the points (a value from 0 to 1).
        double a = Math.sin(latDiff / 2) * Math.sin(latDiff / 2)
                + Math.cos(lat1Rad) * Math.cos(lat2Rad)
                * Math.sin(lonDiff / 2) * Math.sin(lonDiff / 2);

        // "c" turns "a" into the angle between the two points as seen from the Earth's centre.
        double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));

        // Distance along a circle = radius x angle (in radians).
        return EARTH_RADIUS_KM * c;
    }
}