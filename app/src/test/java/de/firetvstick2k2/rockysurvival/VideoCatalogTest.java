package de.firetvstick2k2.rockysurvival;

import org.junit.Test;
import org.json.JSONArray;
import org.json.JSONObject;
import static org.junit.Assert.*;

public class VideoCatalogTest {
    private static final String V1="10000000-0000-0000-0000-000000000001",V2="10000000-0000-0000-0000-000000000002",
        C1="20000000-0000-0000-0000-000000000001",C2="20000000-0000-0000-0000-000000000002";
    private VideoCatalog migrated() throws Exception{
        JSONArray legacy=new JSONArray().put(new JSONObject().put("id",V1).put("name","Tarp Aufbau").put("bytes",500))
            .put(new JSONObject().put("id",V2).put("name","Kocher").put("bytes",1000));
        return VideoCatalog.read(legacy.toString(),"[]");
    }
    private VideoCatalog roundtrip(VideoCatalog c) throws Exception{return VideoCatalog.read(c.indexJson().toString(),c.categoriesJson().toString());}
    @Test public void existingVideosKeepTheirIdNameBytesAndAppearUnsorted() throws Exception{
        VideoCatalog c=migrated();
        assertEquals(2,c.count(VideoCatalog.ROOT));assertEquals(0,c.categories().size());
        assertEquals(new VideoCatalog.Entry(V1,"Tarp Aufbau",500,VideoCatalog.ROOT),c.entry(V1));
        assertEquals(V2,c.inCategory(VideoCatalog.ROOT).get(0).id());
        assertEquals(c.entry(V1),roundtrip(c).entry(V1));
    }
    @Test public void moveOnlyChangesCategoryAndQueuesAreSeparate() throws Exception{
        VideoCatalog c=migrated();c.createCategory(C1,"Tarp-Setups");c.createCategory(C2,"Verpflegung");
        c.move(V1,C1);c.move(V2,C2);c=roundtrip(c);
        assertEquals(new VideoCatalog.Entry(V1,"Tarp Aufbau",500,C1),c.entry(V1));
        assertEquals(0,c.count(VideoCatalog.ROOT));assertEquals(1,c.inCategory(C1).size());
        assertEquals(V2,c.inCategory(C2).get(0).id());c.move(V1,VideoCatalog.ROOT);
        assertEquals(1,c.count(VideoCatalog.ROOT));assertEquals(0,c.count(C1));
    }
    @Test public void renameCategoryRetainsMembershipAndVideoRenameRetainsCategory() throws Exception{
        VideoCatalog c=migrated();c.createCategory(C1,"Tarps");c.move(V1,C1);
        c.renameCategory(C1,"Tarp-Setups");c.rename(V1,"Abspannung");
        c=roundtrip(c);assertEquals("Tarp-Setups",c.category(C1).name());
        assertEquals(new VideoCatalog.Entry(V1,"Abspannung",500,C1),c.entry(V1));
    }
    @Test public void removingCategoryNeverDeletesVideos() throws Exception{
        VideoCatalog c=migrated();c.createCategory(C1,"Medizin");c.move(V1,C1);c.move(V2,C1);
        c.removeCategory(C1);c=roundtrip(c);
        assertNull(c.category(C1));assertEquals(2,c.size());assertEquals(2,c.count(VideoCatalog.ROOT));
        assertEquals(500,c.entry(V1).bytes());assertEquals(1000,c.entry(V2).bytes());
    }
    @Test public void emptyCategoriesPersistAndNamesAreSorted() throws Exception{
        VideoCatalog c=migrated();c.createCategory(C1,"Verpflegung");c.createCategory(C2,"Medizin");
        c=roundtrip(c);assertEquals(2,c.categories().size());assertEquals(C2,c.categories().get(0).id());
        assertEquals(0,c.count(C1));assertEquals(0,c.count(C2));
    }
    @Test public void badNamesAndCaseInsensitiveDuplicatesRejected() throws Exception{
        VideoCatalog c=migrated();c.createCategory(C1,"Medizin");
        for(String invalid:new String[]{"","..","a/b","a\\b","a\nb","Ohne Kategorie","medizin"}){
            try{c.createCategory(C2,invalid);fail(invalid);}catch(IllegalArgumentException expected){}
        }
        assertEquals(1,c.categories().size());
    }
    @Test public void vanishedImportTargetKeepsNewVideoAtRootAndStaleMoveFails() throws Exception{
        VideoCatalog c=VideoCatalog.read("[]","[]");c.createCategory(C1,"Tarps");c.removeCategory(C1);
        assertEquals(VideoCatalog.ROOT,c.add(V1,"Video",123,C1).categoryId());
        try{c.move(V1,C1);fail("Stale target");}catch(java.io.IOException expected){}
        assertEquals(VideoCatalog.ROOT,c.entry(V1).categoryId());
    }
    @Test public void orphanedCategoryReferencePreservesVideoAndCorruptIndexFailsClosed() throws Exception{
        JSONArray raw=new JSONArray().put(new JSONObject().put("id",V1).put("name","Kopie").put("bytes",25).put("category",C1));
        VideoCatalog c=VideoCatalog.read(raw.toString(),"[]");
        assertEquals(VideoCatalog.ROOT,c.entry(V1).categoryId());assertEquals(25,c.entry(V1).bytes());
        raw.put(raw.getJSONObject(0));
        try{VideoCatalog.read(raw.toString(),"[]");fail("Duplicate video ID");}catch(java.io.IOException expected){}
    }
}
