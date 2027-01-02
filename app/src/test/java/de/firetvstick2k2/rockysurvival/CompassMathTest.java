package de.firetvstick2k2.rockysurvival;

import org.junit.Test;
import static org.junit.Assert.*;

public class CompassMathTest {
    @Test public void headingNormalizationWrapsRoundNorth(){
        assertEquals(359,CompassMath.rounded(-1));
        assertEquals(0,CompassMath.rounded(359.9));
        assertEquals(90,CompassMath.rounded(450));
        assertEquals(0,CompassMath.rounded(360));
        assertEquals(-1,CompassMath.rounded(Double.NaN));
        assertEquals(-1,CompassMath.rounded(Double.POSITIVE_INFINITY));
    }
    @Test public void directionsFollowEightSectors(){
        assertEquals("N",CompassMath.direction(0));
        assertEquals("N",CompassMath.direction(22.49));
        assertEquals("NO",CompassMath.direction(22.5));
        assertEquals("O",CompassMath.direction(90));
        assertEquals("SO",CompassMath.direction(135));
        assertEquals("S",CompassMath.direction(180));
        assertEquals("SW",CompassMath.direction(225));
        assertEquals("W",CompassMath.direction(270));
        assertEquals("NW",CompassMath.direction(315));
        assertEquals("N",CompassMath.direction(337.5));
        assertEquals("–",CompassMath.direction(Double.NaN));
    }
    @Test public void smoothingTakesShortestPathAcrossNorth(){
        assertEquals(0,CompassMath.smooth(350,10,0.5),0.0001);
        assertEquals(0,CompassMath.smooth(10,350,0.5),0.0001);
        assertEquals(45,CompassMath.smooth(Double.NaN,45,0.28),0.0001);
        assertTrue(Double.isNaN(CompassMath.smooth(45,Double.NaN,0.28)));
    }
    @Test public void agingDiscardsStaleAndFutureSamples(){
        long now=10_000_000_000L;
        assertTrue(CompassMath.fresh(now,now-CompassMath.MAX_SAMPLE_AGE));
        assertFalse(CompassMath.fresh(now,now-CompassMath.MAX_SAMPLE_AGE-1));
        assertFalse(CompassMath.fresh(now,now+1));
        assertFalse(CompassMath.fresh(now,0));
    }
    @Test public void accelerometerMagnetometerPairMustBeContemporary(){
        long now=10_000_000_000L;
        assertTrue(CompassMath.paired(now,now,now-CompassMath.MAX_PAIR_GAP));
        assertFalse(CompassMath.paired(now,now,now-CompassMath.MAX_PAIR_GAP-1));
        assertFalse(CompassMath.paired(now,now-3_000_000_000L,now-3_000_000_000L));
    }
    @Test public void noHeadingFromImplausibleOrTiltedInput(){
        assertTrue(CompassMath.flat(1));assertTrue(CompassMath.flat(.8f));
        assertFalse(CompassMath.flat(.5f));assertFalse(CompassMath.flat(-1));assertFalse(CompassMath.flat(Float.NaN));
        assertTrue(CompassMath.fieldPlausible(new float[]{30,40,0}));
        assertFalse(CompassMath.fieldPlausible(new float[]{0,0,0}));
        assertFalse(CompassMath.fieldPlausible(new float[]{200,0,0}));
        assertFalse(CompassMath.fieldPlausible(new float[]{Float.NaN,0,0}));
        assertTrue(CompassMath.gravityPlausible(new float[]{0,0,9.81f}));
        assertFalse(CompassMath.gravityPlausible(new float[]{0,0,20}));
        assertFalse(CompassMath.gravityPlausible(null));
    }
    @Test public void largeHeadingUncertaintyIsRejected(){
        assertTrue(CompassMath.headingEstimateUsable(-1));
        assertTrue(CompassMath.headingEstimateUsable(.1f));
        assertFalse(CompassMath.headingEstimateUsable(.6f));
        assertFalse(CompassMath.headingEstimateUsable(Float.NaN));
    }
}
