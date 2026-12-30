package de.firetvstick2k2.rockysurvival;

public final class PackMath {
    public static final int MAX_PEOPLE=50, MAX_DAYS=60, MAX_BASE=999;
    public enum Scale {
        GROUP("Für die Gruppe"), PERSON("Pro Person"), PERSON_DAY("Pro Person und Tag");
        public final String label;
        Scale(String label){this.label=label;}
    }
    private PackMath(){}
    public static int required(int base,Scale scale,int persons,int days){
        if(base<0||base>MAX_BASE||scale==null||persons<1||persons>MAX_PEOPLE||days<1||days>MAX_DAYS)
            throw new IllegalArgumentException("Invalid packing quantity");
        return switch(scale){
            case GROUP -> base;
            case PERSON -> Math.multiplyExact(base,persons);
            case PERSON_DAY -> Math.multiplyExact(Math.multiplyExact(base,persons),days);
        };
    }
    public static int missing(int required,int available){
        if(required<0||available<0)throw new IllegalArgumentException("Negative quantity");
        return Math.max(0,required-available);
    }
}
