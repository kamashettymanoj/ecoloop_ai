package com.ecoloop.util;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

class HaversineUtilTest {

    @Test
    void zeroDistanceForSamePoint() {
        Double d = HaversineUtil.distanceKm(new BigDecimal("17.385044"), new BigDecimal("78.486671"),
                new BigDecimal("17.385044"), new BigDecimal("78.486671"));
        assertNotNull(d);
        assertEquals(0.0, d, 0.001);
    }

    @Test
    void hyderabadToVijayawadaIsAbout250Km() {
        Double d = HaversineUtil.distanceKm(new BigDecimal("17.385044"), new BigDecimal("78.486671"),
                new BigDecimal("16.506174"), new BigDecimal("80.648015"));
        assertNotNull(d);
        assertEquals(250.0, d, 10.0); // ~250 km (computed: 249.8)
    }

    @Test
    void nullWhenEitherSideMissing() {
        assertNull(HaversineUtil.distanceKm(null, new BigDecimal("78.4"), new BigDecimal("17.4"), new BigDecimal("78.5")));
        assertNull(HaversineUtil.distanceKm(new BigDecimal("17.4"), new BigDecimal("78.4"), null, new BigDecimal("78.5")));
    }
}
