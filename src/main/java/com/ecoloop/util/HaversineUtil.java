package com.ecoloop.util;

import java.math.BigDecimal;
import java.math.RoundingMode;

/** Great-circle distance between coordinates (haversine). */
public final class HaversineUtil {

    private static final double EARTH_RADIUS_KM = 6371.0088;

    private HaversineUtil() {
    }

    /**
     * @return distance in km between two coordinates, or {@code null}
     *         when either side lacks coordinates.
     */
    public static Double distanceKm(BigDecimal lat1, BigDecimal lon1, BigDecimal lat2, BigDecimal lon2) {
        if (lat1 == null || lon1 == null || lat2 == null || lon2 == null) {
            return null;
        }
        double la1 = Math.toRadians(lat1.doubleValue());
        double la2 = Math.toRadians(lat2.doubleValue());
        double dLat = la2 - la1;
        double dLon = Math.toRadians(lon2.doubleValue()) - Math.toRadians(lon1.doubleValue());
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(la1) * Math.cos(la2) * Math.sin(dLon / 2) * Math.sin(dLon / 2);
        double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
        return EARTH_RADIUS_KM * c;
    }

    public static double kmToMiles(double km) {
        return km / 1.60934;
    }

    public static BigDecimal kmToMiles(BigDecimal km) {
        return km.multiply(BigDecimal.valueOf(1 / 1.60934)).setScale(2, RoundingMode.HALF_UP);
    }
}
