package de.firetvstick2k2.rockysurvival;
import org.junit.Test;
import static org.junit.Assert.*;
public class PackMathTest {
    @Test public void groupQuantityDoesNotMultiply(){assertEquals(2,PackMath.required(2,PackMath.Scale.GROUP,5,7));}
    @Test public void personalQuantity(){assertEquals(8,PackMath.required(2,PackMath.Scale.PERSON,4,3));}
    @Test public void perPersonPerDay(){assertEquals(24,PackMath.required(2,PackMath.Scale.PERSON_DAY,4,3));}
    @Test public void disabledItemAndMissingStock(){assertEquals(0,PackMath.required(0,PackMath.Scale.PERSON_DAY,50,60));assertEquals(3,PackMath.missing(5,2));assertEquals(0,PackMath.missing(2,5));}
    @Test public void boundedMaximum(){assertEquals(2_997_000,PackMath.required(999,PackMath.Scale.PERSON_DAY,50,60));}
    @Test(expected=IllegalArgumentException.class) public void zeroPersonsRejected(){PackMath.required(1,PackMath.Scale.PERSON,0,1);}
    @Test(expected=IllegalArgumentException.class) public void invalidDayRejected(){PackMath.required(1,PackMath.Scale.PERSON_DAY,1,61);}
    @Test(expected=IllegalArgumentException.class) public void invalidStockRejected(){PackMath.missing(1,-1);}
}
