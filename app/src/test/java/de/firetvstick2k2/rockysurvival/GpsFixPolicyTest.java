package de.firetvstick2k2.rockysurvival;

import org.junit.Test;
import static org.junit.Assert.*;

public class GpsFixPolicyTest {
    private static final long START=100_000_000_000L,NOW=START+10_000_000_000L;
    private GpsFixPolicy.Fix fix(float accuracy,long timestamp,boolean mock){
        return new GpsFixPolicy.Fix(51.5,7.5,accuracy,timestamp,mock);
    }
    @Test public void acceptsFreshGpsFix(){
        assertEquals(GpsFixPolicy.State.VALID,GpsFixPolicy.state(fix(12,NOW-1_000_000_000L,false),START,NOW));
    }
    @Test public void rejectsOldSessionAndFutureTimestamp(){
        assertEquals(GpsFixPolicy.State.OLD,GpsFixPolicy.state(fix(8,START-1,false),START,NOW));
        assertEquals(GpsFixPolicy.State.OLD,GpsFixPolicy.state(fix(8,NOW+1,false),START,NOW));
    }
    @Test public void expiresEvenWithoutNewCallbacks(){
        assertEquals(GpsFixPolicy.State.OLD,GpsFixPolicy.state(fix(8,START,false),START,START+GpsFixPolicy.MAX_AGE_NS+1));
        assertEquals(GpsFixPolicy.State.VALID,GpsFixPolicy.state(fix(8,START,false),START,START+GpsFixPolicy.MAX_AGE_NS));
    }
    @Test public void rejectsUnknownOrInvalidAccuracy(){
        for(float a:new float[]{0,-1,Float.NaN,Float.POSITIVE_INFINITY})
            assertEquals(GpsFixPolicy.State.INVALID,GpsFixPolicy.state(fix(a,NOW,false),START,NOW));
    }
    @Test public void rejectsVeryImpreciseFix(){
        assertEquals(GpsFixPolicy.State.IMPRECISE,GpsFixPolicy.state(fix(251,NOW,false),START,NOW));
        assertEquals(GpsFixPolicy.State.VALID,GpsFixPolicy.state(fix(250,NOW,false),START,NOW));
    }
    @Test public void rejectsMockAndInvalidCoordinates(){
        assertEquals(GpsFixPolicy.State.MOCK,GpsFixPolicy.state(fix(5,NOW,true),START,NOW));
        assertEquals(GpsFixPolicy.State.INVALID,GpsFixPolicy.state(new GpsFixPolicy.Fix(90,7,5,NOW,false),START,NOW));
        assertEquals(GpsFixPolicy.State.INVALID,GpsFixPolicy.state(new GpsFixPolicy.Fix(51,Double.NaN,5,NOW,false),START,NOW));
    }
    @Test public void checksMapBoundsSeparately(){
        assertTrue(GpsFixPolicy.inside(fix(10,NOW,false),50,5,53,10));
        assertFalse(GpsFixPolicy.inside(fix(10,NOW,false),47,10,49,12));
        assertFalse(GpsFixPolicy.inside(null,50,5,53,10));
    }
}
