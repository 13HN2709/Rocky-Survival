package de.firetvstick2k2.rockysurvival;

/** No Android or map dependencies: only a local, recent, plausible GNSS fix is drawable. */
final class GpsFixPolicy {
    static final long MAX_AGE_NS=20_000_000_000L;
    static final float MAX_ACCURACY_METERS=250f;
    private GpsFixPolicy(){}
    record Fix(double lat,double lon,float accuracy,long elapsedNanos,boolean mock){}
    enum State{VALID,OLD,IMPRECISE,INVALID,MOCK}
    static State state(Fix f,long sessionStart,long now){
        if(f==null||!Double.isFinite(f.lat())||!Double.isFinite(f.lon())||
                Math.abs(f.lat())>85.05112878||Math.abs(f.lon())>180||
                !Float.isFinite(f.accuracy())||f.accuracy()<=0)return State.INVALID;
        if(f.mock())return State.MOCK;
        if(f.elapsedNanos()<=0||sessionStart<=0||f.elapsedNanos()<sessionStart||
                now<f.elapsedNanos()||now-f.elapsedNanos()>MAX_AGE_NS)return State.OLD;
        if(f.accuracy()>MAX_ACCURACY_METERS)return State.IMPRECISE;
        return State.VALID;
    }
    static boolean inside(Fix f,double south,double west,double north,double east){
        return f!=null&&f.lat()>=south&&f.lat()<=north&&f.lon()>=west&&f.lon()<=east;
    }
}
