package com.ronec.subdivision;

import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import java.util.List;

public final class TileBlock extends Block {
    public static final IntegerProperty MASK = IntegerProperty.create("mask", 1, 254);
    static final VoxelShape[] SHAPES = new VoxelShape[256];
    static {
        for (int mask = 0; mask < 256; mask++) {
            VoxelShape result = Shapes.empty();
            for (int i = 0; i < 8; i++) if ((mask & (1 << i)) != 0) {
                int x = (i & 1) * 8, y = ((i >> 1) & 1) * 8, z = ((i >> 2) & 1) * 8;
                result = Shapes.or(result, Block.box(x,y,z,x+8,y+8,z+8));
            }
            SHAPES[mask] = result.optimize();
        }
    }
    final SubdivisionMining.Material material;
    TileBlock(SubdivisionMining.Material material, Properties properties) {
        super(properties);
        this.material = material;
        registerDefaultState(stateDefinition.any().setValue(MASK, 254));
    }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) { builder.add(MASK); }
    static int mask(BlockState state) { return state.getBlock() instanceof TileBlock ? state.getValue(MASK) : 255; }
    @Override protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPES[mask(state)];
    }
    @Override protected VoxelShape getOcclusionShape(BlockState state, BlockGetter level, BlockPos pos) {
        return SHAPES[mask(state)];
    }
    @Override protected List<ItemStack> getDrops(BlockState state, LootParams.Builder params) {
        return List.of(new ItemStack(material.fragment.get(), Integer.bitCount(mask(state))));
    }
}
