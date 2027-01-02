package de.firetvstick2k2.rockysurvival;

import java.util.HashSet;
import org.junit.Test;
import static org.junit.Assert.*;

public class CampDirectoryTest {
    @Test public void stableUniqueIdsAndKnownRegions(){
        assertEquals(9,CampDirectory.all().size());
        HashSet<String> ids=new HashSet<>();
        for(CampDirectory.Site site:CampDirectory.all()){
            assertTrue(ids.add(site.id())); assertSame(site,CampDirectory.byId(site.id()));
            assertTrue(site.source().startsWith("https://"));
            assertFalse(site.regions().isEmpty());
            for(String region:site.regions())assertNotNull(MapRegions.byId(region));
        }
        assertNull(CampDirectory.byId("unknown"));
    }
    @Test public void filtersByPrice(){
        assertEquals(5,CampDirectory.filter(null,CampDirectory.Price.FREE).size());
        assertEquals(4,CampDirectory.filter(null,CampDirectory.Price.PAID).size());
        assertEquals(9,CampDirectory.filter(null,null).size());
    }
    @Test public void filtersStatesIncludingCrossBorderEifel(){
        assertEquals(4,CampDirectory.filter("schleswig-holstein",CampDirectory.Price.FREE).size());
        assertEquals(2,CampDirectory.filter("nordrhein-westfalen",CampDirectory.Price.PAID).size());
        assertEquals(2,CampDirectory.filter("rheinland-pfalz",CampDirectory.Price.PAID).size());
        assertTrue(CampDirectory.filter("nordrhein-westfalen",CampDirectory.Price.FREE).isEmpty());
        assertTrue(CampDirectory.filter("berlin",null).isEmpty());
    }
    @Test public void noCoordinatesForRegionalProgramsOrUnverifiedLocation(){
        assertEquals(4,CampDirectory.all().stream().filter(s->s.position()!=null).count());
        for(CampDirectory.Site site:CampDirectory.all())if(site.directory()||site.id().equals("scheuereck"))assertNull(site.position());
    }
    @Test public void prefersAssignedStateAndCountryFallback(){
        var s=CampDirectory.byId("segeberger-heide");
        assertEquals("schleswig-holstein",CampDirectory.mapFor(s,id->true));
        assertEquals("germany",CampDirectory.mapFor(s,id->id.equals("germany")));
        assertNull(CampDirectory.mapFor(s,id->id.equals("nordrhein-westfalen")));
        assertNull(CampDirectory.mapFor(CampDirectory.byId("trekking-sauerland"),id->true));
    }
    @Test public void requiresKnownPointAndActualMapBounds(){
        var s=CampDirectory.byId("segeberger-heide");
        assertTrue(CampDirectory.visibleOn(s,"schleswig-holstein",53,9,55,11));
        assertTrue(CampDirectory.visibleOn(s,"germany",47,5,55,16));
        assertFalse(CampDirectory.visibleOn(s,"germany",48,9,49,11));
        assertFalse(CampDirectory.visibleOn(s,"nordrhein-westfalen",53,9,55,11));
        assertFalse(CampDirectory.visibleOn(CampDirectory.byId("trekking-pfalz"),"germany",47,5,55,16));
        assertFalse(CampDirectory.visibleOn(null,"germany",47,5,55,16));
    }
    @Test public void invalidCoordinatesRejected(){
        assertThrows(IllegalArgumentException.class,()->new CampDirectory.Geo(Double.NaN,7));
        assertThrows(IllegalArgumentException.class,()->new CampDirectory.Geo(52,Double.POSITIVE_INFINITY));
        assertThrows(IllegalArgumentException.class,()->new CampDirectory.Geo(0,0));
    }
}
