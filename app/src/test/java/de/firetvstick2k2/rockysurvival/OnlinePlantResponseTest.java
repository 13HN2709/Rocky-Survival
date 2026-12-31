package de.firetvstick2k2.rockysurvival;

import org.junit.Test;
import org.json.JSONArray;
import org.json.JSONObject;
import java.util.List;
import static org.junit.Assert.*;

public class OnlinePlantResponseTest {
    private JSONObject row(String name,String common,double score) throws Exception{
        return new JSONObject().put("score",score).put("species",new JSONObject()
            .put("scientificName",name).put("genus",new JSONObject().put("scientificNameWithoutAuthor","Bellis"))
            .put("family",new JSONObject().put("scientificNameWithoutAuthor","Asteraceae"))
            .put("commonNames",new JSONArray().put(common))).put("images",new JSONArray().put("ignored.example"));
    }
    @Test public void parserUsesProviderNamesAndDoesNotInspectRelatedImages() throws Exception{
        List<PlantEngine.Suggestion> r=OnlinePlantResponse.parse(new JSONObject()
            .put("results",new JSONArray().put(row("Bellis perennis L.","Gänseblümchen",.42))).toString());
        assertEquals(1,r.size());assertEquals("Bellis perennis L.",r.get(0).species());
        assertEquals("Gänseblümchen",r.get(0).commonName());assertEquals("Bellis",r.get(0).genus());
        assertEquals("Asteraceae",r.get(0).family());assertEquals(.42,r.get(0).score(),.00001);
    }
    @Test public void fiveHighestValidScoresOnlyAndInvalidNamesSkipped() throws Exception{
        JSONArray list=new JSONArray();
        for(int i=0;i<8;i++)list.put(row("Species "+i,"Common "+i,i*.1));
        list.put(row("Out of range","",1.3));list.put(row(" ","",.99));
        List<PlantEngine.Suggestion> r=OnlinePlantResponse.parse(new JSONObject().put("results",list).toString());
        assertEquals(5,r.size());assertEquals("Species 7",r.get(0).species());assertEquals("Species 3",r.get(4).species());
    }
    @Test public void emptyResponseAndBoundedText() throws Exception{
        assertTrue(OnlinePlantResponse.parse("{\"results\":[]}").isEmpty());
        List<PlantEngine.Suggestion> r=OnlinePlantResponse.parse(new JSONObject().put("results",new JSONArray()
            .put(row("A\nB","x".repeat(300),.1))).toString());
        assertEquals("A B",r.get(0).species());assertEquals(180,r.get(0).commonName().length());
    }
}
