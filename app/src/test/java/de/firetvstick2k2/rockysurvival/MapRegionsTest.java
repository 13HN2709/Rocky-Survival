package de.firetvstick2k2.rockysurvival;

import org.junit.Test;
import java.net.URI;
import java.util.HashSet;
import static org.junit.Assert.*;

public class MapRegionsTest {
    @Test public void germanyAndAllSixteenStatesAreOffered(){
        assertEquals(17,MapRegions.all().size());
        var ids=new HashSet<String>();
        for(var region:MapRegions.all()){
            assertTrue(ids.add(region.id()));assertNotNull(MapRegions.byId(region.id()));
            assertFalse(region.sizeHint().isEmpty());
        }
        assertEquals("Deutschland komplett",MapRegions.byId("germany").title());
        assertEquals("Nordrhein-Westfalen",MapRegions.byId("nordrhein-westfalen").title());
        assertNull(MapRegions.byId(null));assertNull(MapRegions.byId("https://example.com"));
    }
    @Test public void onlyFixedHttpsMapsforgeUrlsAreUsed(){
        for(var r:MapRegions.all()){
            URI u=URI.create(r.url());
            assertEquals("https",u.getScheme());assertEquals("download.mapsforge.org",u.getHost());
            assertTrue(u.getPath().endsWith("/"+r.fileName()));assertNull(u.getUserInfo());assertNull(u.getQuery());assertNull(u.getFragment());
        }
        assertEquals("https://download.mapsforge.org/maps/v5/europe/germany.map",MapRegions.byId("germany").url());
        assertEquals("https://download.mapsforge.org/maps/v5/europe/germany/nordrhein-westfalen.map",MapRegions.byId("nordrhein-westfalen").url());
    }
    @Test public void germanyFitsBoundedSeekableFileLimit(){
        assertTrue(MapRegions.sizeAllowed(3L*1024*1024*1024));
        assertTrue(MapRegions.sizeAllowed(MapRegions.MAX_MAP_BYTES));
        assertFalse(MapRegions.sizeAllowed(MapRegions.MAX_MAP_BYTES+1));
        assertFalse(MapRegions.sizeAllowed(0));assertFalse(MapRegions.sizeAllowed(-1));
    }
    @Test public void mapFileNameAndMagicAreValidated(){
        assertTrue(MapRegions.safeMapName("nordrhein-westfalen (1).map"));
        assertTrue(MapRegions.safeMapName("Berlin.MAP"));
        assertFalse(MapRegions.safeMapName("region.zip"));assertFalse(MapRegions.safeMapName("../berlin.map"));
        assertFalse(MapRegions.safeMapName("fake\n.map"));
        assertTrue(MapRegions.magicValid("mapsforge binary OSM".getBytes(java.nio.charset.StandardCharsets.US_ASCII)));
        assertFalse(MapRegions.magicValid(new byte[20]));assertFalse(MapRegions.magicValid(null));
    }
    @Test public void regionAnchorMustBeInsideActualMapBounds(){
        var nrw=MapRegions.byId("nordrhein-westfalen");
        assertTrue(nrw.containsAnchor(50.2,5.8,52.6,9.5));
        assertFalse(nrw.containsAnchor(47.0,10.0,49.5,13.8));
        assertFalse(nrw.containsAnchor(Double.NaN,5.8,52.6,9.5));
        assertFalse(nrw.containsAnchor(52.6,9.5,50.2,5.8));
        for(var r:MapRegions.all())assertTrue(r.containsAnchor(47.0,5.0,56.0,16.0));
    }
}
