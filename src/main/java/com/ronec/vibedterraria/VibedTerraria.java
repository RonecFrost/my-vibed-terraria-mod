package com.ronec.vibedterraria;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.registries.DeferredRegister;

@Mod(VibedTerraria.ID)
public final class VibedTerraria {
    public static final String ID = "vibedterraria";
    private static final DeferredRegister<MapCodec<? extends ChunkGenerator>> GENERATORS =
        DeferredRegister.create(Registries.CHUNK_GENERATOR, ID);
    public VibedTerraria(IEventBus bus) {
        GENERATORS.register("strip", () -> StripGenerator.CODEC);
        GENERATORS.register(bus);
    }
}
