package de.firetvstick2k2.rockysurvival;
import org.junit.Test;
import static org.junit.Assert.*;
public class PlantAtlasTest {
    @Test public void exactTaxonWhitespaceOnly(){
        assertEquals("Fagus sylvatica L.",PlantAtlas.normalize("  Fagus  sylvatica L. "));
        assertNotEquals(PlantAtlas.normalize("Fagus sylvatica L."),PlantAtlas.normalize("Fagus sylvatica subsp. sylvatica"));
    }
    @Test public void redListIsNotAProtectionOrSafetyValue(){
        assertEquals("Ungefährdet",PlantAtlas.redListLabel("*"));
        assertEquals("Vom Aussterben bedroht",PlantAtlas.redListLabel("1"));
        assertEquals("",PlantAtlas.redListLabel("UNKNOWN"));
        assertEquals("",PlantAtlas.redListLabel(null));
    }
    @Test public void searchRankExactAndSeparateWord(){
        assertEquals(0,PlantAtlas.matchRank("efeu","Gewöhnlicher Efeu · Efeu"));
        assertEquals(1,PlantAtlas.matchRank("efeu","Kolchischer Efeu"));
        assertEquals(2,PlantAtlas.matchRank("efeu","Efeublatt-Alpenveilchen"));
        assertEquals(3,PlantAtlas.matchRank("efeu","Sommerefeu"));
        assertEquals(9,PlantAtlas.matchRank("efeu","Rotbuche"));
    }
    @Test public void cosmeticAuthorAliasesOnly(){
        assertEquals(PlantAtlas.dedupeKey("Hedera colchica (K. Koch) K. Koch","Kolchischer Efeu"),PlantAtlas.dedupeKey("Hedera colchica (K.Koch) K.Koch","Kolchischer Efeu"));
        assertNotEquals(PlantAtlas.dedupeKey("Hedera helix L.","Gewöhnlicher Efeu"),PlantAtlas.dedupeKey("Hedera helix subsp. helix","Gewöhnlicher Efeu"));
        assertTrue(PlantAtlas.isInfraspecific("Hedera helix subsp. helix"));
        assertFalse(PlantAtlas.isInfraspecific("Hedera helix L."));
    }

    private static PlantAtlas actualAtlas() throws Exception{
        java.nio.file.Path assets=java.nio.file.Path.of("src/main/assets");
        if(!java.nio.file.Files.isDirectory(assets))assets=java.nio.file.Path.of("app/src/main/assets");
        java.nio.file.Path root=assets;
        return new PlantAtlas(path->java.nio.file.Files.newInputStream(root.resolve(path)));
    }
    @Test public void actualDandelionOneEverydayGroupAndAllDetails() throws Exception{
        PlantAtlas a=actualAtlas();
        assertTrue(a.available());
        PlantAtlas.SearchResult r=a.search("Löwenzahn");
        assertEquals(1,r.everydayCount());assertEquals(1,r.simpleCount());
        assertEquals("Taraxacum sect. Ruderalia Kirschner et al.",r.entries().get(0).scientific());
        assertTrue(r.entries().size()>100);
        assertEquals(r.entries().get(0),a.search("loewenzahn").entries().get(0));
        assertEquals(r.entries().get(0),a.search("Pusteblume").entries().get(0));
    }
    @Test public void actualBrambleOneEverydayGroupAndAllDetails() throws Exception{
        PlantAtlas a=actualAtlas();PlantAtlas.SearchResult r=a.search("Brombeere");
        assertEquals(1,r.everydayCount());assertEquals(1,r.simpleCount());
        assertEquals("Rubus sect. Rubus",r.entries().get(0).scientific());
        assertTrue(r.entries().size()>100);
        assertTrue(a.profile(r.entries().get(0).scientific()).optBoolean("group"));
    }
    @Test public void actualEverydayPotatoAndHabitats() throws Exception{
        PlantAtlas a=actualAtlas();
        assertEquals("Solanum tuberosum L.",a.search("Kartoffel").entries().get(0).scientific());
        assertEquals("PREPARATION",a.profile("Solanum tuberosum L.").getString("foodStatus"));
        assertEquals(10,a.starterProfiles("ALL").size());
        assertEquals(1,a.starterProfiles("KULTUR").size());
        assertTrue(a.starterProfiles("GEHOELZ").stream().anyMatch(n->n.scientific().equals("Rubus sect. Rubus")));
        assertTrue(a.starterProfiles("WIESE").stream().anyMatch(n->n.scientific().startsWith("Taraxacum sect. Ruderalia")));
        assertTrue(a.starterProfiles("GIFTIG").stream().allMatch(n->a.profile(n.scientific()).optString("foodStatus").equals("TOXIC")));
    }
    @Test public void genericSearchIsLimitedOnlyInSimplePresentation() throws Exception{
        PlantAtlas a=actualAtlas();PlantAtlas.SearchResult r=a.search("wegerich");
        assertEquals(0,r.everydayCount());assertTrue(r.entries().size()>5);assertEquals(5,r.simpleCount());
        assertEquals(0,a.search("qxyznotaplant").entries().size());
    }
    @Test public void noTaxonRelabelForRecognition() throws Exception{
        PlantAtlas a=actualAtlas();
        assertNull(a.profile("Taraxacum acroglossum Dahlst."));
        assertNull(a.profile("Rubus armeniacus Focke"));
        assertNull(a.profile("Digitalis minor L."));
    }
    @Test public void pendingSearchCanBeCancelled() throws Exception{
        PlantAtlas a=actualAtlas();
        Thread.currentThread().interrupt();
        try{a.search("Löwenzahn");fail("Expected cancellation");}
        catch(java.util.concurrent.CancellationException expected){}
        finally{Thread.interrupted();}
    }
}
