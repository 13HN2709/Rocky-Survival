package de.firetvstick2k2.rockysurvival;

import java.util.concurrent.atomic.AtomicInteger;
import org.junit.Test;
import static org.junit.Assert.*;

public class RouteDialogFlowTest {
    @Test public void followUpRunsOnlyAfterDismissAndOnlyOnce(){
        RouteDialogFlow flow=new RouteDialogFlow(); Object dialog=new Object();
        AtomicInteger calls=new AtomicInteger();
        flow.opened(dialog); flow.choose(dialog,calls::incrementAndGet);
        assertEquals(0,calls.get());
        Runnable next=flow.dismissed(dialog); assertNotNull(next); next.run();
        assertEquals(1,calls.get()); assertNull(flow.dismissed(dialog));
    }
    @Test public void ordinaryCancelHasNoFollowUp(){
        RouteDialogFlow flow=new RouteDialogFlow(); Object dialog=new Object();
        flow.opened(dialog); assertNull(flow.dismissed(dialog));
    }
    @Test public void pauseCancelsSelectedFollowUp(){
        RouteDialogFlow flow=new RouteDialogFlow(); Object dialog=new Object();
        flow.opened(dialog); flow.choose(dialog,()->fail("Canceled action"));
        flow.cancel(); assertNull(flow.dismissed(dialog));
    }
    @Test public void staleCallbackCannotConsumeNewDialog(){
        RouteDialogFlow flow=new RouteDialogFlow(); Object old=new Object(),current=new Object();
        Runnable expected=()->{};
        flow.opened(old); flow.choose(old,()->fail("Old action"));
        flow.cancel(); flow.opened(current); flow.choose(current,expected);
        flow.choose(old,()->fail("Stale selection")); assertNull(flow.dismissed(old));
        assertSame(expected,flow.dismissed(current));
    }
    @Test public void firstSelectionWinsAndNextDialogStartsEmpty(){
        RouteDialogFlow flow=new RouteDialogFlow(); Object one=new Object(),two=new Object();
        Runnable expected=()->{};
        flow.opened(one); flow.choose(one,expected); flow.choose(one,()->fail("Duplicate"));
        assertSame(expected,flow.dismissed(one)); flow.opened(two);assertNull(flow.dismissed(two));
    }
}
