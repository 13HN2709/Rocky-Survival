package de.firetvstick2k2.rockysurvival;

import org.junit.Test;
import static org.junit.Assert.*;

public class MapTileBudgetTest {
    private static final long MIB=1024L*1024L;
    @Test public void tallPhoneNeedsMoreThanOldFixedBudget(){
        var p=MapTileBudget.plan(1080,2400,704,256*MIB);
        assertNotNull(p);assertEquals(20,p.capacity());assertEquals(1.2,p.overdraw(),0);
        assertTrue(p.bytes()>24*MIB);
    }
    @Test public void highDensityPhoneHasFullWorkingSet(){
        var p=MapTileBudget.plan(1440,3200,960,256*MIB);
        assertNotNull(p);assertEquals(MapTileBudget.required(1440,3200,960,1.2),p.capacity());
        assertTrue(p.bytes()<=256*MIB/3);
    }
    @Test public void orientationHasSameRectangularBudget(){
        assertEquals(MapTileBudget.plan(1080,2400,704,256*MIB),MapTileBudget.plan(2400,1080,704,256*MIB));
    }
    @Test public void lowerMemoryDropsOverdrawNotVisibleTiles(){
        var p=MapTileBudget.plan(1080,2400,704,105*MIB);
        assertNotNull(p);assertEquals(1.0,p.overdraw(),0);
        assertEquals(MapTileBudget.required(1080,2400,704,1.0),p.capacity());
        assertTrue(p.bytes()<=35*MIB);
    }
    @Test public void rejectsInsufficientBudgetInsteadOfThrashing(){
        assertNull(MapTileBudget.plan(1080,2400,704,32*MIB));
        assertNull(MapTileBudget.plan(1440,3200,960,0));
    }
    @Test public void arbitraryEdgeOffsetsFitAndMemoryIsBounded(){
        for(int w:new int[]{320,720,1080,1440,2200})for(int h:new int[]{360,1280,2400,3200}){
            for(int tile:new int[]{256,512,704,960}){
                var p=MapTileBudget.plan(w,h,tile,512*MIB);
                if(p!=null){
                    assertTrue(p.capacity()>=MapTileBudget.required(w,h,tile,p.overdraw()));
                    assertTrue(p.bytes()<=96*MIB);
                    assertEquals((long)p.capacity()*tile*tile*4,p.bytes());
                }
            }
        }
        assertThrows(IllegalArgumentException.class,()->MapTileBudget.required(0,100,256,1.2));
    }
}
