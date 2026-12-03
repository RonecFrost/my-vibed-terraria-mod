package com.ronec.subdivision;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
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

    record Placement(BlockPos pos, int bit) {}

    // Move across the clicked face into the adjoining half-cell, possibly in
    // another parent block. Only air or a partial block of the exact material
    // is eligible. Mixed-material parent blocks are intentionally unsupported.
    static Placement placement(Level level, BlockPos clicked, Vec3 location, Direction face, SubdivisionMining.Material held) {
        Vec3 relative = location.subtract(Vec3.atLowerCornerOf(clicked));
        double x = Math.max(0.000001, Math.min(.999999,relative.x));
        double y = Math.max(0.000001, Math.min(.999999,relative.y));
        double z = Math.max(0.000001, Math.min(.999999,relative.z));
        // Do not clamp the coordinate normal to the face.
        if (face.getAxis() == Direction.Axis.X) x = relative.x;
        if (face.getAxis() == Direction.Axis.Y) y = relative.y;
        if (face.getAxis() == Direction.Axis.Z) z = relative.z;
        Vec3 point = new Vec3(clicked.getX()+x,clicked.getY()+y,clicked.getZ()+z)
            .add(Vec3.atLowerCornerOf(face.getNormal()).scale(.0001));
        BlockPos pos = BlockPos.containing(point);
        int bit = (point.x-pos.getX() >= .5 ? 1 : 0) | (point.y-pos.getY() >= .5 ? 2 : 0) | (point.z-pos.getZ() >= .5 ? 4 : 0);
        BlockState state = level.getBlockState(pos);
        if (state.isAir()) return new Placement(pos,bit);
        if (state.getBlock() instanceof TileBlock tile && tile.material.acceptsFragment(held)
            && (TileBlock.mask(state) & (1 << bit)) == 0) return new Placement(pos,bit);
        return null;
    }

    @Override public InteractionResult useOn(UseOnContext context) {
        Player player = context.getPlayer();
        if (player == null || player.isSpectator() || !player.getAbilities().mayBuild) return InteractionResult.PASS;
        Level level = context.getLevel();
        Placement target = placement(level,context.getClickedPos(),context.getClickLocation(),context.getClickedFace(),material);
        if (target == null) return InteractionResult.PASS;
        BlockPos pos = target.pos();
        int bit = target.bit();
        if (level.isOutsideBuildHeight(pos) || !level.getWorldBorder().isWithinBounds(pos) || !level.mayInteract(player,pos)) return InteractionResult.FAIL;
        if (!level.isUnobstructed(null,TileBlock.SHAPES[1 << bit].move(pos.getX(),pos.getY(),pos.getZ())))
            return InteractionResult.FAIL;
        if (level.isClientSide) return InteractionResult.SUCCESS;
        BlockState state = level.getBlockState(pos);
        int mask = (state.isAir() ? 0 : TileBlock.mask(state)) | (1 << bit);
        BlockState replacement = mask == 255 ? material.original.get().defaultBlockState()
            : material.tile.get().defaultBlockState().setValue(TileBlock.MASK,mask);
        if (!level.setBlock(pos,replacement,Block.UPDATE_ALL)) return InteractionResult.FAIL;
        if (!player.isCreative()) context.getItemInHand().shrink(1);
        var sound = replacement.getSoundType();
        level.playSound(null,pos,sound.getPlaceSound(),SoundSource.BLOCKS,(sound.getVolume()+1)/2,sound.getPitch()*.8f);
        return InteractionResult.CONSUME;
    }
}
