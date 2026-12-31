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
}
