package com.ronec.subdivision;

public final class MiningTimingTest {
    private static int ticksForEight(float speed) {
        double progress = 0;
        int count = 0, ticks = 0;
        while (count < 8 && ticks < 10000) {
            progress += MiningTiming.perTick(speed);
            ticks++;
            if (MiningTiming.ready(progress)) {
                count++;
                progress = MiningTiming.remainder(progress);
            }
        }
        return ticks;
    }
    public static void main(String[] args) {
        for (float speed : new float[]{1f/150,1f/45,1f/20,1f/12,1f/8,1f/6,1f}) {
            int expected = Math.max(8,(int)Math.ceil(1.0/speed-0.00001));
            int actual = ticksForEight(speed);
            if (Math.abs(actual-expected)>1) throw new AssertionError(speed+": "+actual+" expected "+expected);
        }
        if (MiningTiming.perTick(0)!=0 || MiningTiming.perTick(-1)!=0 || MiningTiming.perTick(Float.NaN)!=0)
            throw new AssertionError("Invalid speed must not mine");
        if (MiningTiming.perTick(10)!=1) throw new AssertionError("One tile per tick cap");
        System.out.println("Mining timing regression passed");
    }
}
