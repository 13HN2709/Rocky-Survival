package de.firetvstick2k2.rockysurvival;

import org.junit.Test;
import java.net.URI;
import java.util.HashSet;
import java.util.Set;
import static org.junit.Assert.*;

public class OutdoorGuideTest {
    @Test public void allEntriesHaveUniqueStableIdsAndRequiredContent() {
        assertEquals(34,OutdoorGuide.all().size());
        Set<String> ids=new HashSet<>();
        for(OutdoorGuide.Entry e:OutdoorGuide.all()){
            assertTrue(ids.add(e.id()));
            assertTrue(e.id().matches("[a-z0-9-]+"));
            assertFalse(e.title().isBlank());
            assertFalse(e.preview().isBlank());
            assertTrue(e.steps().size()>=3);
            assertFalse(e.tip().isBlank());
            assertFalse(e.caution().isBlank());
            assertSame(e,OutdoorGuide.find(e.id()));
        }
    }
    @Test public void sourcesAreExplicitHttpsLinks(){
        for(OutdoorGuide.Entry e:OutdoorGuide.all()){
            assertFalse(e.sources().isEmpty());
            for(OutdoorGuide.Source s:e.sources()){
                URI u=URI.create(s.url());
                assertEquals("https",u.getScheme());
                assertNotNull(u.getHost());
                assertNull(u.getUserInfo());
                assertFalse(s.title().isBlank());
            }
        }
    }
    @Test public void allSevenCategoriesHaveEntries(){
        assertEquals(7,OutdoorGuide.Category.values().length);
        for(OutdoorGuide.Category c:OutdoorGuide.Category.values()){
            assertSame(c,OutdoorGuide.Category.fromKey(c.name()));
            assertFalse(OutdoorGuide.search("",c,Set.of(),false).isEmpty());
        }
        assertNull(OutdoorGuide.Category.fromKey("broken"));
        assertNull(OutdoorGuide.find("missing"));
    }
    @Test public void wordSearchAndGermanFolding(){
        assertEquals("gewaesser kohlenmonoxid",OutdoorGuide.fold("Gewässer, Kohlenmonoxid!"));
        assertEquals(OutdoorGuide.fold("Küche"),OutdoorGuide.fold("Kueche"));
        assertTrue(OutdoorGuide.search("PFANNENBROT Wasser",OutdoorGuide.Category.COOK,Set.of(),false).stream().anyMatch(e->e.id().equals("flatbread")));
        assertTrue(OutdoorGuide.search("nicht vorhandener suchbegriff 98374",null,Set.of(),false).isEmpty());
    }
    @Test public void recipeCategoryHasTwentyIndependentRecipes(){
        var r=OutdoorGuide.search("",OutdoorGuide.Category.COOK,Set.of(),false);
        assertEquals(20,r.size());
        for(var e:r)assertTrue(e.steps().get(0).startsWith("Zutaten"));
        assertTrue(r.stream().anyMatch(e->e.id().equals("cold-beans")));
    }
    @Test public void favoritesIntersectWithSearchAndCategory(){
        Set<String> favorites=Set.of("flatbread","notruf","missing");
        assertEquals(2,OutdoorGuide.search("",null,favorites,true).size());
        assertEquals("flatbread",OutdoorGuide.search("Mehl",OutdoorGuide.Category.COOK,favorites,true).get(0).id());
        assertTrue(OutdoorGuide.search("",null,Set.of(),true).isEmpty());
    }
    @Test public void returnedCollectionsCannotBeMutated(){
        try{OutdoorGuide.all().clear();fail();}catch(UnsupportedOperationException expected){}
        try{OutdoorGuide.find("flatbread").steps().clear();fail();}catch(UnsupportedOperationException expected){}
        try{OutdoorGuide.search("",null,Set.of(),false).clear();fail();}catch(UnsupportedOperationException expected){}
    }
    @Test public void keySafetyTextPresentNotAClinicalValidation(){
        assertTrue(OutdoorGuide.find("notruf").caution().contains("setzt keinen Notruf ab"));
        assertTrue(OutdoorGuide.find("water-treat").caution().contains("chemisch"));
        assertTrue(OutdoorGuide.find("fire-safety").caution().contains("Kohlenmonoxid"));
        assertTrue(OutdoorGuide.find("flatbread").caution().contains("Rohen Teig"));
        assertTrue(OutdoorGuide.find("cold-beans").caution().contains("Trockenbohnen"));
    }
}
