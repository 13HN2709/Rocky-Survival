package de.firetvstick2k2.rockysurvival;
import org.junit.Test;
import org.json.JSONObject;
import org.json.JSONArray;
import static org.junit.Assert.*;
public class OnlinePlantArticleTest {
    private JSONObject page(String text) throws Exception {
        return new JSONObject().put("ns",0).put("pagelanguage","de").put("title","Test")
            .put("pageprops",new JSONObject().put("wikibase_item","Q123")).put("lastrevid",42).put("extract",text);
    }
    private String wrap(JSONObject page) throws Exception{
        return new JSONObject().put("query",new JSONObject().put("pages",new JSONArray().put(page))).toString();
    }
    @Test public void scientificNameNotCommonName(){
        assertEquals("Hedera helix",OnlinePlantArticle.taxon("Hedera helix L."));
        assertEquals("Hedera helix subsp. helix",OnlinePlantArticle.taxon("Hedera helix subsp. helix"));
        assertEquals("",OnlinePlantArticle.taxon("Efeu"));assertEquals("",OnlinePlantArticle.taxon("Hedera helix agg."));
    }
    @Test public void fixedEndpoint(){
        assertEquals("de.wikipedia.org",OnlinePlantArticle.endpoint("Hedera helix L.").getHost());
        assertTrue(OnlinePlantArticle.endpoint("Hedera helix L.").toString().contains("titles=Hedera+helix"));
    }
    @Test public void exactTaxonAndRevision() throws Exception{
        OnlinePlantArticle.Article a=OnlinePlantArticle.parse("Hedera helix L.",wrap(page("Die Art Hedera helix ist ein Beispieltext.")));
        assertNotNull(a);assertEquals("https://de.wikipedia.org/w/index.php?oldid=42",a.source());
        assertNull(OnlinePlantArticle.parse("Hedera helix L.",wrap(page("Hedera helixensis ist ein falscher Testname."))));
        assertNull(OnlinePlantArticle.parse("Hedera helix subsp. helix",wrap(page("Hedera helix ist ein Beispiel."))));
    }
    @Test public void rejectMissingAndDisambiguation() throws Exception{
        JSONObject p=page("Hedera helix");p.getJSONObject("pageprops").put("disambiguation","");
        assertNull(OnlinePlantArticle.parse("Hedera helix L.",wrap(p)));
        assertNull(OnlinePlantArticle.parse("Hedera helix L.",wrap(page("Hedera helix").put("missing",true))));
    }
    @Test public void rejectInvalidLanguageAndRevision() throws Exception{
        assertNull(OnlinePlantArticle.parse("Hedera helix L.",wrap(page("Hedera helix").put("pagelanguage","en"))));
        assertNull(OnlinePlantArticle.parse("Hedera helix L.",wrap(page("Hedera helix").put("lastrevid",0))));
    }
    @Test public void artSpecificLinks(){
        assertTrue(OnlinePlantArticle.floraWeb("Hedera helix L.").endsWith("2760"));
        assertEquals("",OnlinePlantArticle.floraWeb("Hedera helix L. subsp. test"));
        assertTrue(OnlinePlantArticle.externalSearch("Hedera helix L.").endsWith("Hedera+helix"));
    }

    @Test public void cancelledRequestStopsBeforeConnection() throws Exception{
        OnlinePlantArticle.Request r=new OnlinePlantArticle.Request();
        r.cancel();r.cancel();
        try{r.check();fail("Cancelled request must not connect");}
        catch(java.io.InterruptedIOException expected){}
    }
}
