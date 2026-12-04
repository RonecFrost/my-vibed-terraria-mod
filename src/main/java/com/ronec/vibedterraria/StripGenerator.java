package com.ronec.vibedterraria;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.biome.BiomeManager;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import net.minecraft.world.level.levelgen.NoiseSettings;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.blending.Blender;
import java.util.concurrent.CompletableFuture;

public final class StripGenerator extends NoiseBasedChunkGenerator {
    public static final MapCodec<StripGenerator> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
        BiomeSource.CODEC.fieldOf("biome_source").forGetter(StripGenerator::getBiomeSource),
        NoiseGeneratorSettings.CODEC.fieldOf("settings").forGetter(g -> g.originalSettings)
    ).apply(instance, StripGenerator::new));
    private final Holder<NoiseGeneratorSettings> originalSettings;
    public StripGenerator(BiomeSource biomes, Holder<NoiseGeneratorSettings> settings) {
        super(biomes, extended(settings));
        this.originalSettings=settings;
    }
    private static Holder<NoiseGeneratorSettings> extended(Holder<NoiseGeneratorSettings> settings) {
        var s=settings.value();
        var n=s.noiseSettings();
        return Holder.direct(new NoiseGeneratorSettings(
            new NoiseSettings(StripBounds.MIN_Y,StripBounds.HEIGHT,n.noiseSizeHorizontal(),n.noiseSizeVertical()),
            s.defaultBlock(),s.defaultFluid(),s.noiseRouter(),s.surfaceRule(),s.spawnTarget(),s.seaLevel(),
            s.disableMobGeneration(),s.aquifersEnabled(),s.oreVeinsEnabled(),s.useLegacyRandomSource()));
    }
    @Override protected MapCodec<? extends ChunkGenerator> codec() { return CODEC; }
    static boolean inside(ChunkPos pos) { return StripBounds.insideChunk(pos.x(),pos.z()); }
    @Override public CompletableFuture<ChunkAccess> fillFromNoise(Blender blender, RandomState random, StructureManager structures, ChunkAccess chunk) {
        if (inside(chunk.getPos())) return super.fillFromNoise(blender,random,structures,chunk);
        // One continuous barrier shell. Beyond the shell, chunks remain empty,
        // rather than allocating billions of redundant barrier blocks.
        addWall(chunk);
        return CompletableFuture.completedFuture(chunk);
    }
    private static void addWall(ChunkAccess chunk) {
        int bx=chunk.getPos().x()*16,bz=chunk.getPos().z()*16;
        var cursor=new BlockPos.MutableBlockPos();
        var barrier=Blocks.BARRIER.defaultBlockState();
        for (int x=bx;x<bx+16;x++) for (int z=bz;z<bz+16;z++) {
            if (!StripBounds.wall(x,z)) continue;
            for (int y=StripBounds.MIN_Y;y<StripBounds.WORLD_TOP;y++)
                chunk.setBlockState(cursor.set(x,y,z),barrier,0);
        }
    }
    @Override public void buildSurface(WorldGenRegion region,StructureManager structures,RandomState random,ChunkAccess chunk) {
        if (inside(chunk.getPos())) super.buildSurface(region,structures,random,chunk);
    }
    @Override public void applyCarvers(WorldGenRegion region,long seed,RandomState random,BiomeManager biomes,StructureManager structures,ChunkAccess chunk) {
        if (inside(chunk.getPos())) super.applyCarvers(region,seed,random,biomes,structures,chunk);
    }
    @Override public void applyBiomeDecoration(WorldGenLevel region,ChunkAccess chunk,StructureManager structures) {
        if (inside(chunk.getPos())) super.applyBiomeDecoration(region,chunk,structures);
    }
    @Override public void spawnOriginalMobs(WorldGenRegion region) {
        if (inside(region.getCenter())) super.spawnOriginalMobs(region);
    }
    @Override public int getBaseHeight(int x,int z,Heightmap.Types type,LevelHeightAccessor accessor,RandomState random) {
        if (!StripBounds.inside(x,z)) return StripBounds.MIN_Y;
        return super.getBaseHeight(x,z,type,accessor,random);
    }
}
