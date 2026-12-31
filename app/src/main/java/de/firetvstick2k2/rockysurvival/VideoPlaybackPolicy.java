package de.firetvstick2k2.rockysurvival;

/** Pure playback policy; no file, network, decoder or Android access. */
final class VideoPlaybackPolicy {
    private VideoPlaybackPolicy(){}
    static long checkpoint(long position,long duration,boolean ended){
        if(ended||position<5000||duration<=0||position>=duration-2000)return 0;
        return position;
    }
    static long seek(long position,long delta,long duration){
        if(duration<=0)return 0;
        long p=Math.max(0,Math.min(position,duration));
        if(delta>0)return p+Math.min(delta,duration-p);
        return p-Math.min(delta==Long.MIN_VALUE?Long.MAX_VALUE:-delta,p);
    }
    static boolean keepAwake(boolean visible,boolean hasVideo,boolean failed,boolean playing,boolean requested,boolean buffering){
        return visible&&hasVideo&&!failed&&(playing||(requested&&buffering));
    }
    static float zoom(float scale,float factor){
        if(!Float.isFinite(scale)||!Float.isFinite(factor)||factor<=0)return 1f;
        return Math.max(1f,Math.min(4f,scale*factor));
    }
    static float pan(float offset,int size,float scale){
        if(!Float.isFinite(offset)||!Float.isFinite(scale)||size<1)return 0f;
        float limit=Math.max(0,size*(scale-1f)/2f);
        return Math.max(-limit,Math.min(limit,offset));
    }
}
