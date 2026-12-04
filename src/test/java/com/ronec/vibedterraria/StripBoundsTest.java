package com.ronec.vibedterraria;
public final class StripBoundsTest {
    public static void main(String[] args) {
        if(StripBounds.MAX_X-StripBounds.MIN_X!=8400 || StripBounds.MAX_Z-StripBounds.MIN_Z!=128
           || StripBounds.HEIGHT!=2560 || StripBounds.BUILD_TOP-StripBounds.MIN_Y!=2400) throw new AssertionError("Dimensions");
        if(!StripBounds.inside(0,-64)||!StripBounds.inside(0,63)||StripBounds.inside(0,64)||StripBounds.inside(0,-65)) throw new AssertionError("Z bounds");
        if(!StripBounds.wall(0,-65)||!StripBounds.wall(0,64)||!StripBounds.wall(-4193,0)||!StripBounds.wall(4208,0)||StripBounds.wall(0,65)) throw new AssertionError("Shell");
        if(!StripBounds.canBuild(0,479,0)||StripBounds.canBuild(0,480,0)||StripBounds.canBuild(0,100,64)) throw new AssertionError("Build bounds");
        System.out.println("Strip geometry regression passed");
    }
}
