package de.firetvstick2k2.rockysurvival;

/** Capacity must cover the whole rectangular draw area, including partially visible edge tiles. */
final class MapTileBudget {
    private static final long MIB=1024L*1024L;
    private static final long MAX_BYTES=96*MIB;
    private MapTileBudget(){}
    record Plan(int capacity,double overdraw,long bytes){}
    static int required(int w,int h,int tile,double overdraw){
        if(w<=0||h<=0||w>32768||h>32768||tile<=0||tile>4096||
                !Double.isFinite(overdraw)||overdraw<1||overdraw>1.2)throw new IllegalArgumentException("Invalid map dimensions");
        // ceil plus one handles any pixel offset; extra two slots cover in-flight edge jobs.
        long columns=(long)Math.ceil(w*overdraw/tile)+1;
        long rows=(long)Math.ceil(h*overdraw/tile)+1;
        long slots=Math.max(8,columns*rows+2);
        if(slots>Integer.MAX_VALUE)throw new IllegalArgumentException("Tile capacity overflow");
        return (int)slots;
    }
    static Plan plan(int width,int height,int tile,long maxHeap){
        if(maxHeap<=0)return null;
        long limit=Math.min(MAX_BYTES,maxHeap/3);
        for(double overdraw:new double[]{1.2,1.0}){
            int count=required(width,height,tile,overdraw);
            long bytes=(long)count*tile*tile*4;
            if(bytes<=limit)return new Plan(count,overdraw,bytes);
        }
        // Never knowingly choose fewer entries than the full frame needs: that causes cache churn.
        return null;
    }
}
