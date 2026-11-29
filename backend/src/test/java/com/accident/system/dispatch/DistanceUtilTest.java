package com.accident.system.dispatch;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class DistanceUtilTest {

    @Test
    void samePointHasZeroDistance() {
        double result = DistanceUtil.distanceKm(6.9344, 79.8428, 6.9344, 79.8428);
        assertEquals(0.0, result, 0.0001);
    }

    @Test
    void oneDegreeOfLatitudeIsAboutOneHundredElevenKm() {
        // Known fact: 1 degree of latitude is about 111.19 km.
        double result = DistanceUtil.distanceKm(0.0, 0.0, 1.0, 0.0);
        assertEquals(111.19, result, 0.01);
    }

    @Test
    void shortDistanceInsideCityIsCorrect() {
        // 0.01 degree of latitude is about 1.11 km, a typical nearby-service distance.
        double result = DistanceUtil.distanceKm(6.9344, 79.8428, 6.9444, 79.8428);
        assertEquals(1.11, result, 0.01);
    }

    @Test
    void distanceIsTheSameInBothDirections() {
        double colomboToKandy = DistanceUtil.distanceKm(6.9344, 79.8428, 7.2906, 80.6337);
        double kandyToColombo = DistanceUtil.distanceKm(7.2906, 80.6337, 6.9344, 79.8428);
        assertEquals(colomboToKandy, kandyToColombo, 0.0001);
    }

    @Test
    void colomboToKandyIsAboutNinetySixKm() {
        // Straight-line distance. The road is longer, so this is smaller than the road distance.
        double result = DistanceUtil.distanceKm(6.9344, 79.8428, 7.2906, 80.6337);
        assertEquals(96.0, result, 2.0);
    }
}