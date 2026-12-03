package com.ronec.subdivision;

/** Pure timing math shared by the server mining loop and regression checks. */
final class MiningTiming {
    static final double EPSILON = 1e-7;
    private MiningTiming() {}
    static double perTick(float vanillaProgress) {
        if (!(vanillaProgress > 0) || Float.isNaN(vanillaProgress)) return 0;
        // One tile costs one eighth of a full block. A one-tile-per-tick
        // ceiling prevents a high-tier tool deleting several tiles in one tick.
        return Math.min(1.0, 8.0 * vanillaProgress);
    }
    static boolean ready(double progress) { return progress >= 1.0 - EPSILON; }
    static double remainder(double progress) { return Math.max(0,progress - 1.0); }
}
