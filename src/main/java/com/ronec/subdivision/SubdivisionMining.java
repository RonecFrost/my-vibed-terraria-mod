package com.ronec.subdivision;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import java.util.function.Supplier;

@Mod(SubdivisionMining.ID)
public final class SubdivisionMining {
    public static final String ID = "subdivisionmining";
    static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(Registries.BLOCK, ID);
    static final DeferredRegister<Item> ITEMS = DeferredRegister.create(Registries.ITEM, ID);
    public enum Material {
        STONE("stone", () -> Blocks.STONE),
        COBBLESTONE("cobblestone", () -> Blocks.COBBLESTONE),
        DIRT("dirt", () -> Blocks.DIRT),
        DEEPSLATE("deepslate", () -> Blocks.DEEPSLATE),
        IRON_ORE("iron_ore", () -> Blocks.IRON_ORE),
        COAL_ORE("coal_ore", () -> Blocks.COAL_ORE),
        DIAMOND_ORE("diamond_ore", () -> Blocks.DIAMOND_ORE);
        public final String id;
        public final Supplier<Block> original;
        public final DeferredHolder<Block, TileBlock> tile;
        public final DeferredHolder<Item, Item> fragment;
        Material(String id, Supplier<Block> original) {
            this.id = id;
            this.original = original;
            this.fragment = ITEMS.register(id + "_fragment", () -> new FragmentItem(this));
            this.tile = BLOCKS.register(id + "_tiles", () -> new TileBlock(this,
                BlockBehaviour.Properties.ofFullCopy(original.get()).noLootTable().noOcclusion()));
        }
        public Item dropFragment() {
            return (this == STONE ? COBBLESTONE : this).fragment.get();
        }
        public boolean acceptsFragment(Material held) {
            return this == held || (this == STONE && held == COBBLESTONE);
        }
        public static Material of(BlockState state) {
            if (state.getBlock() instanceof TileBlock tile) return tile.material;
            for (Material m : values()) if (state.is(m.original.get())) return m;
            return null;
        }
    }
    public SubdivisionMining(IEventBus bus) {
        Material.values();
        BLOCKS.register(bus);
        ITEMS.register(bus);
        bus.addListener(this::registerNetwork);
    }
    private void registerNetwork(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToServer(MiningRequest.TYPE, MiningRequest.CODEC, MiningRequest::handle);
    }
    public static ResourceLocation id(String path) { return ResourceLocation.fromNamespaceAndPath(ID, path); }
}
