package de.firetvstick2k2.rockysurvival;

import org.junit.Test;
import java.net.URI;
import static org.junit.Assert.*;

public class PlantRecognitionModeTest {
    @Test public void defaultAndCorruptPreferenceStayOffline(){
        assertEquals(PlantRecognitionMode.OFFLINE_TEACHER,PlantRecognitionMode.fromSaved(null));
        assertEquals(PlantRecognitionMode.OFFLINE_TEACHER,PlantRecognitionMode.fromSaved("unknown"));
        assertEquals(PlantRecognitionMode.OFFLINE_TEACHER,PlantRecognitionMode.fromSaved("OFFLINE"));
        assertEquals(3,PlantRecognitionMode.values().length);
    }
    @Test(expected=IllegalArgumentException.class) public void offlineCannotCreateNetworkEndpoint(){
        PlantRecognitionMode.OFFLINE_TEACHER.endpoint("test-key");
    }
    @Test public void explicitRegionalAndWorldEndpoints(){
        URI de=PlantRecognitionMode.ONLINE_DE.endpoint("A&b=1+2");
        assertEquals("https",de.getScheme());assertEquals("my-api.plantnet.org",de.getHost());
        assertEquals("/v2/identify/k-middle-europe",de.getPath());
        assertTrue(de.getRawQuery().endsWith("api-key=A%26b%3D1%2B2"));
        assertTrue(de.getRawQuery().contains("lang=de"));
        assertTrue(PlantRecognitionMode.ONLINE_DE.regionalRecommendation);
        assertEquals("/v2/identify/all",PlantRecognitionMode.ONLINE_WORLD.endpoint("key").getPath());
        assertFalse(PlantRecognitionMode.ONLINE_WORLD.regionalRecommendation);
    }
    @Test public void directPhotoUploadRequiresOnlineModeOptInAndKey(){
        for(PlantRecognitionMode m:PlantRecognitionMode.values()){
            assertFalse(m.directPhotoUpload(false,true));assertFalse(m.directPhotoUpload(true,false));
            assertEquals(m.isOnline(),m.directPhotoUpload(true,true));
        }
    }
    @Test public void invalidKeyRejected(){
        for(String bad:new String[]{null,"","a b","a\n","ä","a".repeat(257)})assertFalse(PlantRecognitionMode.validKey(bad));
        assertTrue(PlantRecognitionMode.validKey("a-B_+0"));
    }
    @Test public void quotaAuthenticationAndNetworkErrorsArePlain(){
        assertTrue(PlantRecognitionMode.responseError(429).contains("Kontingent"));
        assertTrue(PlantRecognitionMode.responseError(401).contains("Schlüssel"));
        assertTrue(PlantRecognitionMode.responseError(302).contains("nicht verfügbar"));
    }
    @Test public void weakAndCloseScoresAreUnclearNotSafetySignals(){
        assertTrue(PlantRecognitionMode.unclear(.084,.062));
        assertTrue(PlantRecognitionMode.unclear(.214,.172));
        assertTrue(PlantRecognitionMode.unclear(.6,.55));
        assertTrue(PlantRecognitionMode.unclear(Double.NaN,0));
        assertFalse(PlantRecognitionMode.unclear(.8,.1));
    }
}
