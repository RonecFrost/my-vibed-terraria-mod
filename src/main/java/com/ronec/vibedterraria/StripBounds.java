package com.ronec.vibedterraria;
public final class StripBounds {
    private StripBounds() {}
    // 525 columns east-west, 8 north-south. Boundaries are chunk aligned.
    public static final int MIN_X=-4192, MAX_X=4208, MIN_Z=-64, MAX_Z=64;
    public static final int MIN_Y=-1920, BUILD_TOP=480, WORLD_TOP=640;
    public static final int HEIGHT=WORLD_TOP-MIN_Y;
    public static boolean inside(int x,int z) {
        return x>=MIN_X && x<MAX_X && z>=MIN_Z && z<MAX_Z;
    }
    public static boolean insideChunk(int x,int z) { return inside(x*16,z*16); }
    public static boolean wall(int x,int z) {
        return ((x==MIN_X-1 || x==MAX_X) && z>=MIN_Z-1 && z<=MAX_Z)
            || ((z==MIN_Z-1 || z==MAX_Z) && x>=MIN_X-1 && x<=MAX_X);
    }
    public static boolean canBuild(int x,int y,int z) {
        return inside(x,z) && y>=MIN_Y && y<BUILD_TOP;
    }
}
