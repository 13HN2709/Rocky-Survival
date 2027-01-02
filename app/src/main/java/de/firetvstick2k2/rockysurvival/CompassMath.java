package de.firetvstick2k2.rockysurvival;

/** Platform-independent display math and conservative sensor plausibility checks. */
final class CompassMath {
    private static final String[] DIRECTIONS={"N","NO","O","SO","S","SW","W","NW"};
    static final long MAX_SAMPLE_AGE=2_000_000_000L;
    static final long MAX_PAIR_GAP=500_000_000L;
    private CompassMath(){}
    static double normalize(double degrees){
        if(!Double.isFinite(degrees))return Double.NaN;
        double n=degrees%360.0;return n<0?n+360.0:n==0?0:n;
    }
    static int rounded(double degrees){
        if(!Double.isFinite(degrees))return -1;
        return (int)Math.round(normalize(degrees))%360;
    }
    static String direction(double degrees){
        if(!Double.isFinite(degrees))return "–";
        return DIRECTIONS[((int)Math.floor((normalize(degrees)+22.5)/45.0))%8];
    }
    static double smooth(double old,double current,double weight){
        if(!Double.isFinite(current))return Double.NaN;
        if(!Double.isFinite(old)||!Double.isFinite(weight)||weight<0||weight>1)return normalize(current);
        double delta=normalize(normalize(current)-normalize(old)+180)-180;
        return normalize(old+weight*delta);
    }
    static boolean fresh(long now,long stamp){return stamp>0&&now>=stamp&&now-stamp<=MAX_SAMPLE_AGE;}
    static boolean paired(long now,long first,long second){
        return fresh(now,first)&&fresh(now,second)&&Math.abs(first-second)<=MAX_PAIR_GAP;
    }
    // Screen facing the sky, at most about 45 degrees away from horizontal.
    static boolean flat(float up){return Float.isFinite(up)&&up>=0.7071067f&&up<=1.00001f;}
    // Broad heuristics, not sensor calibration or a guarantee of heading accuracy.
    static boolean fieldPlausible(float[] field){
        double v=norm(field);return Double.isFinite(v)&&v>=15&&v<=100;
    }
    static boolean gravityPlausible(float[] gravity){
        double v=norm(gravity);return Double.isFinite(v)&&v>=7&&v<=13;
    }
    static double norm(float[] v){
        if(v==null||v.length<3||!Float.isFinite(v[0])||!Float.isFinite(v[1])||!Float.isFinite(v[2]))return Double.NaN;
        return Math.sqrt((double)v[0]*v[0]+(double)v[1]*v[1]+(double)v[2]*v[2]);
    }
    static boolean headingEstimateUsable(float radians){
        // Negative means the optional estimate is not provided by the sensor.
        return Float.isFinite(radians)&&(radians==-1||(radians>=0&&radians<=Math.PI/6));
    }
}
