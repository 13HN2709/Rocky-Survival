package de.firetvstick2k2.rockysurvival;

import org.junit.Test;
import static org.junit.Assert.*;

public class FootRouteTest {
    private static final FootRoute.Bounds BOX=new FootRoute.Bounds(51,7,53,9);
    private static final FootRoute.Point START=new FootRoute.Point(52,8),END=new FootRoute.Point(52.001,8);
    private static String geo(String coords,String length){
        return "{\"type\":\"FeatureCollection\",\"features\":[{\"type\":\"Feature\",\"properties\":{\"creator\":\"BRouter-1.7.10\",\"track-length\":\""+length+"\"},\"geometry\":{\"type\":\"LineString\",\"coordinates\":"+coords+"}}]}";
    }
    private static final String VALID="[[8,52],[8,52.0005],[8,52.001]]";
    @Test public void twoValidPoints(){assertTrue(FootRoute.canRoute(START,END,BOX));}
    @Test public void identicalOrFarPointsRejected(){
        assertFalse(FootRoute.canRoute(START,START,BOX));
        assertFalse(FootRoute.canRoute(START,new FootRoute.Point(52.5,8),BOX));
        assertFalse(FootRoute.canRoute(START,new FootRoute.Point(52,9.1),BOX));
        assertFalse(FootRoute.canRoute(null,END,BOX));
    }
    @Test public void parsesRealCoordinateOrderAndLength(){
        FootRoute.Track t=FootRoute.parse(geo(VALID,"111"),START,END,BOX);
        assertEquals(3,t.points().size());assertEquals(START,t.points().get(0));
        assertEquals(END,t.points().get(2));assertEquals(111,t.meters(),0);
    }
    @Test public void elevationOptional(){assertEquals(3,FootRoute.parse(geo("[[8,52,15],[8,52.0005,17],[8,52.001,15]]","111"),START,END,BOX).points().size());}
    @Test public void rejectsErrorAndMissingTrack(){
        assertThrows(IllegalArgumentException.class,()->FootRoute.parse("missing segment",START,END,BOX));
        assertThrows(IllegalArgumentException.class,()->FootRoute.parse(null,START,END,BOX));
        assertThrows(IllegalArgumentException.class,()->FootRoute.parse("{}",START,END,BOX));
    }
    @Test public void rejectsWrongEndpoints(){
        assertThrows(IllegalArgumentException.class,()->FootRoute.parse(geo("[[8,52.01],[8,52.011]]","111"),START,END,BOX));
        assertThrows(IllegalArgumentException.class,()->FootRoute.parse(geo("[[8,52.001],[8,52]]","111"),START,END,BOX));
    }
    @Test public void rejectsOutsideOrImplausibleResult(){
        assertThrows(IllegalArgumentException.class,()->FootRoute.parse(geo("[[8,52],[10,52],[8,52.001]]","111"),START,END,BOX));
        assertThrows(IllegalArgumentException.class,()->FootRoute.parse(geo(VALID,"5000"),START,END,BOX));
        assertThrows(IllegalArgumentException.class,()->FootRoute.parse(geo(VALID,"NaN"),START,END,BOX));
    }
    @Test public void rejectsWrongGeometryAndOversize(){
        assertThrows(IllegalArgumentException.class,()->FootRoute.parse(geo(VALID,"111").replace("LineString","Point"),START,END,BOX));
        assertThrows(IllegalArgumentException.class,()->FootRoute.parse(geo(VALID,"111").replace("BRouter-","other-"),START,END,BOX));
        assertThrows(IllegalArgumentException.class,()->FootRoute.parse(" ".repeat(FootRoute.MAX_CHARS+1),START,END,BOX));
    }
}
