package de.firetvstick2k2.rockysurvival;

import org.junit.Test;
import java.util.Arrays;
import static org.junit.Assert.*;

public class TeacherPlantMathTest {
    @Test public void teacherShortEdgeAndCenterGeometry(){
        assertArrayEquals(new int[]{690,518,86,0},PlantMath.teacherGeometry(1500,1125));
        assertArrayEquals(new int[]{518,690,0,86},PlantMath.teacherGeometry(1125,1500));
        assertArrayEquals(new int[]{518,518,0,0},PlantMath.teacherGeometry(512,512));
    }
    @Test public void teacherConstantRgbAndShape(){
        float[] tensor=PlantMath.preprocessTeacher(new int[]{0xffff0000},1,1);
        int plane=518*518;
        assertEquals(plane*3,tensor.length);
        assertEquals((1f-.485f)/.229f,tensor[0],.00001);
        assertEquals((0f-.456f)/.224f,tensor[plane],.00001);
        assertEquals((0f-.406f)/.225f,tensor[plane*2],.00001);
    }
    @Test public void cropKeepsCenterAndAvoidsPanoramaAllocation(){
        int[] pixels=new int[12];
        for(int y=0;y<2;y++){pixels[y*6]=pixels[y*6+1]=0xffff0000;pixels[y*6+2]=pixels[y*6+3]=0xff00ff00;pixels[y*6+4]=pixels[y*6+5]=0xff0000ff;}
        float[] data=PlantMath.preprocessTeacher(pixels,6,2);
        int plane=518*518,i=259*518+259;
        assertEquals((0f-.485f)/.229f,data[i],.01);
        assertEquals((1f-.456f)/.224f,data[plane+i],.01);
        assertEquals((0f-.406f)/.225f,data[plane*2+i],.01);
        int[] wide=new int[2048];Arrays.fill(wide,0xff336699);
        assertEquals(3*plane,PlantMath.preprocessTeacher(wide,2048,1).length);
    }
    @Test public void teacherIsOfflineAndModeRestoresExplicitly(){
        assertFalse(PlantRecognitionMode.OFFLINE_TEACHER.isOnline());
        assertFalse(PlantRecognitionMode.OFFLINE_TEACHER.regionalRecommendation);
        assertEquals(PlantRecognitionMode.OFFLINE_TEACHER,PlantRecognitionMode.fromSaved("OFFLINE_TEACHER"));
        try{PlantRecognitionMode.OFFLINE_TEACHER.endpoint("key");fail("No online endpoint");}catch(IllegalArgumentException expected){}
    }
}
