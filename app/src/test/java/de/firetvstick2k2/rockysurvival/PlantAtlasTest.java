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
}
