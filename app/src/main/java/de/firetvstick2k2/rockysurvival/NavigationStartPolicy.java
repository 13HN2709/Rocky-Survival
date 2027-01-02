package de.firetvstick2k2.rockysurvival;

/** A route start taken from GNSS must be reliably recent, not just drawable. */
final class NavigationStartPolicy {
    static final long MAX_ROUTE_AGE_NS=10_000_000_000L;
    static final float MAX_ROUTE_ACCURACY_METERS=50;
    private NavigationStartPolicy(){}
    static FootRoute.Point point(GpsFixPolicy.Fix fix,long sessionStart,long now,FootRoute.Bounds bounds){
        if(GpsFixPolicy.state(fix,sessionStart,now)!=GpsFixPolicy.State.VALID||
                fix.accuracy()>MAX_ROUTE_ACCURACY_METERS||now-fix.elapsedNanos()>MAX_ROUTE_AGE_NS||
                Math.abs(fix.lat())>85)return null;
        FootRoute.Point p=new FootRoute.Point(fix.lat(),fix.lon());
        return bounds.contains(p)?p:null;
    }
    static boolean ready(boolean gpsStart,FootRoute.Point start,FootRoute.Point target,FootRoute.Bounds bounds){
        if(target==null||!bounds.contains(target))return false;
        return gpsStart||FootRoute.canRoute(start,target,bounds);
    }
}
