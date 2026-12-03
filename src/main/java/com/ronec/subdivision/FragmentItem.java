package com.ronec.subdivision;

import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraft.sounds.SoundSource;

final class FragmentItem extends Item {
    final SubdivisionMining.Material material;
    FragmentItem(SubdivisionMining.Material material) {
        super(new Item.Properties());
        this.material = material;
    }

    // A right-click on an exposed internal face selects the empty half-cell beside it.
    static int placementBit(BlockPos pos, Vec3 location, net.minecraft.core.Direction face, BlockState state, SubdivisionMining.Material held) {
        if (!(state.getBlock() instanceof TileBlock tile) || !tile.material.acceptsFragment(held)) return -1;
        Vec3 point = location.add(Vec3.atLowerCornerOf(face.getNormal()).scale(.0001));
        double x = point.x - pos.getX(), y = point.y - pos.getY(), z = point.z - pos.getZ();
        if (x < 0 || x >= 1 || y < 0 || y >= 1 || z < 0 || z >= 1) return -1;
        int bit = (x >= .5 ? 1 : 0) | (y >= .5 ? 2 : 0) | (z >= .5 ? 4 : 0);
        return (TileBlock.mask(state) & (1 << bit)) == 0 ? bit : -1;
    }

    @Override public InteractionResult useOn(UseOnContext context) {
        Player player = context.getPlayer();
        if (player == null || player.isSpectator() || !player.getAbilities().mayBuild) return InteractionResult.PASS;
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        BlockState state = level.getBlockState(pos);
        int bit = placementBit(pos, context.getClickLocation(), context.getClickedFace(), state, material);
        if (bit < 0) return InteractionResult.PASS;
        if (!level.getWorldBorder().isWithinBounds(pos) || !level.mayInteract(player,pos)) return InteractionResult.FAIL;
        if (!level.isUnobstructed(null,TileBlock.SHAPES[1 << bit].move(pos.getX(),pos.getY(),pos.getZ())))
            return InteractionResult.FAIL;
        if (level.isClientSide) return InteractionResult.SUCCESS;
        TileBlock tile = (TileBlock)state.getBlock();
        int mask = TileBlock.mask(state) | (1 << bit);
        BlockState replacement = mask == 255 ? tile.material.original.get().defaultBlockState() : state.setValue(TileBlock.MASK,mask);
        if (!level.setBlock(pos,replacement,Block.UPDATE_ALL)) return InteractionResult.FAIL;
        if (!player.isCreative()) context.getItemInHand().shrink(1);
        var sound = replacement.getSoundType();
        level.playSound(null,pos,sound.getPlaceSound(),SoundSource.BLOCKS,(sound.getVolume()+1)/2,sound.getPitch()*.8f);
        return InteractionResult.CONSUME;
    }
}
