package de.firetvstick2k2.rockysurvival;
import org.junit.Test;
import static org.junit.Assert.*;
public class VideoPlaybackPolicyTest {
    @Test public void resumeInMiddle(){assertEquals(12000,VideoPlaybackPolicy.checkpoint(12000,30000,false));}
    @Test public void doNotResumeAtEnd(){assertEquals(0,VideoPlaybackPolicy.checkpoint(29000,30000,false));assertEquals(0,VideoPlaybackPolicy.checkpoint(15000,30000,true));}
    @Test public void noUnknownResume(){assertEquals(0,VideoPlaybackPolicy.checkpoint(12000,-1,false));assertEquals(0,VideoPlaybackPolicy.checkpoint(3000,30000,false));}
    @Test public void seekClamped(){assertEquals(0,VideoPlaybackPolicy.seek(5000,-10000,30000));assertEquals(30000,VideoPlaybackPolicy.seek(25000,10000,30000));}
    @Test public void seekUnknownOrOverflow(){assertEquals(0,VideoPlaybackPolicy.seek(5000,10000,-1));assertEquals(Long.MAX_VALUE,VideoPlaybackPolicy.seek(Long.MAX_VALUE-4,10,Long.MAX_VALUE));assertEquals(0,VideoPlaybackPolicy.seek(999,Long.MIN_VALUE,2000));}
    @Test public void onlyVisibleVideoKeepsScreen(){assertTrue(VideoPlaybackPolicy.keepAwake(true,true,false,true,true,false));assertTrue(VideoPlaybackPolicy.keepAwake(true,true,false,false,true,true));assertFalse(VideoPlaybackPolicy.keepAwake(false,true,false,true,true,false));assertFalse(VideoPlaybackPolicy.keepAwake(true,false,false,true,true,false));assertFalse(VideoPlaybackPolicy.keepAwake(true,true,false,false,false,false));assertFalse(VideoPlaybackPolicy.keepAwake(true,true,true,true,true,false));}
    @Test public void zoomBounds(){assertEquals(4f,VideoPlaybackPolicy.zoom(3f,3f),0f);assertEquals(1f,VideoPlaybackPolicy.zoom(2f,.1f),0f);assertEquals(1f,VideoPlaybackPolicy.zoom(Float.NaN,2f),0f);}
    @Test public void panBounds(){assertEquals(50f,VideoPlaybackPolicy.pan(100,100,2f),0f);assertEquals(-50f,VideoPlaybackPolicy.pan(-100,100,2f),0f);assertEquals(0f,VideoPlaybackPolicy.pan(100,100,1f),0f);}
}
