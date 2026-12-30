package de.firetvstick2k2.rockysurvival;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Model input normalization and ranking, without any edibility inference. */
public final class PlantMath {
    static final int SIZE=512, CLASSES=7806;
    private static final float[] MEAN={0.485f,0.456f,0.406f};
    private static final float[] STD={0.229f,0.224f,0.225f};
    private PlantMath(){}

    private record Axis(int[] source, double[] weights) {}
    private static double kernel(double x) {
        x=Math.abs(x);
        if(x<1) return ((1.5*x-2.5)*x)*x+1;
        if(x<2) return ((-0.5*x+2.5)*x-4)*x+2;
        return 0;
    }
    // Separable, pixel-centred cubic resampling with antialias support for shrinking.
    // The pinned upstream reference uses Pillow bicubic; real output parity is a
    // separate qualification, not assumed just because the kernel is similar.
    private static Axis[] axes(int input,int output) {
        Axis[] result=new Axis[output];
        double scale=(double)input/output, filter=Math.max(scale,1.0), radius=2*filter;
        for(int i=0;i<output;i++){
            double centre=(i+0.5)*scale-0.5;
            int lo=Math.max(0,(int)Math.ceil(centre-radius)),hi=Math.min(input-1,(int)Math.floor(centre+radius));
            int[] indices=new int[hi-lo+1];double[] weights=new double[indices.length];double sum=0;
            for(int j=0;j<indices.length;j++){indices[j]=lo+j;weights[j]=kernel((indices[j]-centre)/filter);sum+=weights[j];}
            if(Math.abs(sum)<1e-12)throw new IllegalArgumentException("Invalid resize");
            for(int j=0;j<weights.length;j++)weights[j]/=sum;
            result[i]=new Axis(indices,weights);
        }
        return result;
    }
    static int clipped(double value){return (int)Math.max(0,Math.min(255,Math.round(value)));}
    public static float[] preprocess(int[] rgb,int width,int height){
        if(rgb==null||width<1||height<1||width>2048||height>2048||rgb.length!=width*height)
            throw new IllegalArgumentException("Invalid or oversized photo");
        Axis[] ax=axes(width,SIZE),ay=axes(height,SIZE);
        int[] intermediate=new int[SIZE*height];
        for(int y=0;y<height;y++)for(int x=0;x<SIZE;x++){
            Axis a=ax[x];double r=0,g=0,b=0;
            for(int j=0;j<a.source.length;j++){
                int argb=rgb[y*width+a.source[j]];
                double w=a.weights[j];r+=((argb>>>16)&255)*w;g+=((argb>>>8)&255)*w;b+=(argb&255)*w;
            }
            intermediate[y*SIZE+x]=0xff000000|(clipped(r)<<16)|(clipped(g)<<8)|clipped(b);
        }
        int plane=SIZE*SIZE;
        float[] out=new float[3*plane];
        for(int y=0;y<SIZE;y++)for(int x=0;x<SIZE;x++){
            Axis a=ay[y];double r=0,g=0,b=0;
            for(int j=0;j<a.source.length;j++){
                int argb=intermediate[a.source[j]*SIZE+x];double w=a.weights[j];
                r+=((argb>>>16)&255)*w;g+=((argb>>>8)&255)*w;b+=(argb&255)*w;
            }
            int i=y*SIZE+x;
            out[i]=(clipped(r)/255f-MEAN[0])/STD[0];
            out[plane+i]=(clipped(g)/255f-MEAN[1])/STD[1];
            out[2*plane+i]=(clipped(b)/255f-MEAN[2])/STD[2];
        }
        return out;
    }
    public record Candidate(int index,double score) {}
    /** Scores are relative model softmax values, not verified probabilities of safe consumption. */
    public static List<Candidate> rank(float[] logits,int count){
        if(logits==null||logits.length!=CLASSES||count<1||count>10)throw new IllegalArgumentException("Invalid model result");
        float max=Float.NEGATIVE_INFINITY;
        for(float v:logits){if(!Float.isFinite(v))throw new IllegalArgumentException("Nonfinite model result");max=Math.max(max,v);}
        double spread=0;
        List<Candidate> best=new ArrayList<>(count);
        for(int i=0;i<logits.length;i++){
            double value=Math.exp((double)logits[i]-max);spread+=value;
            Candidate c=new Candidate(i,value);
            if(best.size()<count||value>best.get(best.size()-1).score()){
                best.add(c);
                best.sort(Comparator.comparingDouble(Candidate::score).reversed().thenComparingInt(Candidate::index));
                if(best.size()>count)best.remove(best.size()-1);
            }
        }
        if(!(spread>0)||!Double.isFinite(spread))throw new IllegalArgumentException("Invalid normalization");
        List<Candidate> result=new ArrayList<>(count);
        for(Candidate c:best)result.add(new Candidate(c.index(),c.score()/spread));
        return result;
    }
}
