package de.firetvstick2k2.rockysurvival;
import org.junit.Test;
import static org.junit.Assert.*;

public class NavigationStartPolicyTest {
    private static final long START=1_000_000_000L,NOW=20_000_000_000L;
    private static final FootRoute.Bounds BOX=new FootRoute.Bounds(51,7,53,9);
    private static final FootRoute.Point A=new FootRoute.Point(52,8),B=new FootRoute.Point(52.001,8);
    private GpsFixPolicy.Fix fix(float accuracy,long time,boolean mock){
        return new GpsFixPolicy.Fix(52,8,accuracy,time,mock);
    }
    @Test public void acceptsFreshAccurateFix(){
        assertEquals(A,NavigationStartPolicy.point(fix(5,NOW,false),START,NOW,BOX));
        assertEquals(A,NavigationStartPolicy.point(fix(50,NOW-10_000_000_000L,false),START,NOW,BOX));
    }
    @Test public void rejectsOldAndBeforeSession(){
        assertNull(NavigationStartPolicy.point(fix(5,NOW-10_000_000_001L,false),START,NOW,BOX));
        assertNull(NavigationStartPolicy.point(fix(5,START-1,false),START,NOW,BOX));
    }
    @Test public void rejectsInaccurateMissingMockAndFuture(){
        assertNull(NavigationStartPolicy.point(fix(51,NOW,false),START,NOW,BOX));
        assertNull(NavigationStartPolicy.point(null,START,NOW,BOX));
        assertNull(NavigationStartPolicy.point(fix(5,NOW,true),START,NOW,BOX));
        assertNull(NavigationStartPolicy.point(fix(5,NOW+1,false),START,NOW,BOX));
    }
    @Test public void rejectsOutsideLocalMap(){
        assertNull(NavigationStartPolicy.point(fix(5,NOW,false),START,NOW,new FootRoute.Bounds(49,4,50,6)));
    }
    @Test public void gpsStartRequiresOnlyChosenLocalTarget(){
        assertTrue(NavigationStartPolicy.ready(true,null,B,BOX));
        assertFalse(NavigationStartPolicy.ready(true,null,null,BOX));
        assertFalse(NavigationStartPolicy.ready(true,null,new FootRoute.Point(52,9.5),BOX));
    }
    @Test public void manualStartRequiresTwoValidDistinctPoints(){
        assertTrue(NavigationStartPolicy.ready(false,A,B,BOX));
        assertFalse(NavigationStartPolicy.ready(false,null,B,BOX));
        assertFalse(NavigationStartPolicy.ready(false,A,A,BOX));
        assertFalse(NavigationStartPolicy.ready(false,A,null,BOX));
        assertFalse(NavigationStartPolicy.ready(false,A,new FootRoute.Point(52.5,8),BOX));
    }
}
