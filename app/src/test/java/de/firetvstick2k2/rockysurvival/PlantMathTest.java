package de.firetvstick2k2.rockysurvival;
import org.junit.Test;
import java.util.List;
import static org.junit.Assert.*;

public class PlantMathTest {
    @Test public void constantColorChannels(){
        float[] p=PlantMath.preprocessTeacher(new int[]{0xffff8000},1,1);
        int n=518*518;
        assertEquals(3*n,p.length);
        for(int i:new int[]{0,300,65535,n-1}){
            assertEquals((1f-.485f)/.229f,p[i],1e-5f);
            assertEquals((128f/255f-.456f)/.224f,p[n+i],1e-5f);
            assertEquals((0f-.406f)/.225f,p[2*n+i],1e-5f);
        }
    }
    @Test public void rectangularSolidAndFiniteEdges(){
        int[] b={0xff0055aa,0xff0055aa,0xff0055aa,0xff0055aa,0xff0055aa,0xff0055aa};
        float[] p=PlantMath.preprocessTeacher(b,3,2);
        for(float u:p)assertTrue(Float.isFinite(u));
        assertEquals((85f/255f-.456f)/.224f,p[518*518+20],1e-5f);
    }
    @Test(expected=IllegalArgumentException.class) public void rejectsWrongDimensions(){PlantMath.preprocessTeacher(new int[3],2,2);}
    @Test public void stableRankAndExtremeLogits(){
        float[] logits=new float[7806];
        logits[6]=10000;logits[12]=9999;logits[9]=9999;
        List<PlantMath.Candidate> r=PlantMath.rank(logits,5);
        assertEquals(6,r.get(0).index());assertEquals(9,r.get(1).index());assertEquals(12,r.get(2).index());
        assertTrue(r.get(0).score()>r.get(1).score());
        assertEquals(1,r.get(0).score()+r.get(1).score()+r.get(2).score(),1e-6);
    }
    @Test public void equalRankIsNotHighConfidence(){
        var x=PlantMath.rank(new float[7806],5);
        for(int i=0;i<5;i++){assertEquals(i,x.get(i).index());assertEquals(1.0/7806,x.get(i).score(),1e-9);}
    }
    @Test(expected=IllegalArgumentException.class) public void rejectsNaN(){float[] x=new float[7806];x[0]=Float.NaN;PlantMath.rank(x,5);}
    @Test(expected=IllegalArgumentException.class) public void rejectsWrongLogitCount(){PlantMath.rank(new float[5],5);}
}
