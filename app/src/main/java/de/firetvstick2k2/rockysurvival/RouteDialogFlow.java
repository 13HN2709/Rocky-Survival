package de.firetvstick2k2.rockysurvival;

/** Single-use UI-thread handoff; selected actions run only after the actual dialog dismissal. */
final class RouteDialogFlow {
    private Object current;
    private Runnable next;
    void opened(Object token){
        if(token==null)throw new IllegalArgumentException("Dialog token required");
        current=token;next=null;
    }
    void choose(Object token,Runnable action){
        if(current!=null&&current==token&&next==null)next=action;
    }
    Runnable dismissed(Object token){
        if(current==null||current!=token)return null;
        Runnable action=next;
        current=null;next=null;
        return action;
    }
    void cancel(){current=null;next=null;}
}
