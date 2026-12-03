package com.ronec.subdivision;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.level.BlockEvent;
import java.util.WeakHashMap;
import java.util.Map;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

@EventBusSubscriber(modid=SubdivisionMining.ID)
public final class MiningEngine {
    record Target(BlockPos pos, int bit, BlockState state) {}
    private static final class Progress {
        long tick = Long.MIN_VALUE;
        long lastRequest = Long.MIN_VALUE;
        int requestedMode;
        ServerLevel requestLevel;
        Target target;
        ServerLevel level;
        int mode;
        double amount;
        BlockPos carryParent;
        ItemStack tool = ItemStack.EMPTY;
    }
    private static final Map<ServerPlayer,Progress> PROGRESS = new WeakHashMap<>();
    // Input packets renew a short lease; progress is advanced exactly once per server tick.
    static void request(ServerPlayer player, int mode) {
        if (mode == 0) { PROGRESS.remove(player); return; }
        Progress p = PROGRESS.computeIfAbsent(player, k -> new Progress());
        if (p.requestLevel != player.serverLevel() || p.requestedMode != mode) {
            p.amount = 0; p.carryParent = null;
        }
        p.requestLevel = player.serverLevel();
        p.requestedMode = mode;
        p.lastRequest = player.serverLevel().getGameTime();
    }
    @SubscribeEvent public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        Progress p = PROGRESS.get(player);
        if (p == null) return;
        long now = player.serverLevel().getGameTime();
        if (p.requestLevel != player.serverLevel() || now - p.lastRequest > 4 || player.isSpectator() || !player.isAlive() || !player.getAbilities().mayBuild) {
            PROGRESS.remove(player); return;
        }
        tick(player,p.requestedMode);
    }
    private static void tick(ServerPlayer player, int mode) {
        ServerLevel level = player.serverLevel();
        if (player.isSpectator() || !player.getAbilities().mayBuild || !player.isAlive()) return;
        Progress p = PROGRESS.computeIfAbsent(player, k -> new Progress());
        long now = level.getGameTime();
        if (p.level == level && p.tick == now) return;
        Target target = select(player, mode);
        ItemStack held = player.getMainHandItem();
        boolean sameSession = p.level == level && p.tick == now - 1 && p.mode == mode
            && ItemStack.isSameItemSameComponents(p.tool,held);
        boolean nextPieceOfParent = p.carryParent != null && target != null && p.carryParent.equals(target.pos);
        if (!sameSession || (!java.util.Objects.equals(p.target,target) && !nextPieceOfParent)) p.amount = 0;
        p.carryParent = null;
        p.tick = now; p.level = level; p.target = target; p.mode = mode; p.tool = held.copy();
        if (target == null || !level.mayInteract(player,target.pos) || !level.getWorldBorder().isWithinBounds(target.pos)) { p.amount = 0; return; }
        var material = SubdivisionMining.Material.of(target.state);
        if (material == null) return;
        BlockState original = material.original.get().defaultBlockState();
        // Vanilla progress already includes hardness, held tool, enchantments,
        // haste, fatigue, underwater/airborne penalties and harvest suitability.
        // The same calculation applies to subdivision modes in creative for testing.
        float speed = original.getDestroyProgress(player,level,target.pos);
        double delta = MiningTiming.perTick(speed);
        if (delta <= 0) { p.amount = 0; return; }
        p.amount += delta;
        if (!MiningTiming.ready(p.amount)) return;
        double carry = MiningTiming.remainder(p.amount);
        p.amount = 0;
        if (!level.getBlockState(target.pos).equals(target.state)) return;
        if (NeoForge.EVENT_BUS.post(new BlockEvent.BreakEvent(level,target.pos,target.state,player)).isCanceled()) return;
        int remainder = TileBlock.mask(target.state) & ~(1 << target.bit);
        if (remainder == TileBlock.mask(target.state)) return;
        BlockState replacement = remainder == 0 ? Blocks.AIR.defaultBlockState()
            : material.tile.get().defaultBlockState().setValue(TileBlock.MASK,remainder);
        boolean drops = !player.isCreative() && (!original.requiresCorrectToolForDrops() || player.hasCorrectToolForDrops(original))
            && level.getGameRules().getBoolean(GameRules.RULE_DOBLOCKDROPS);
        if (!level.setBlock(target.pos,replacement,Block.UPDATE_ALL)) return;
        if (drops) Block.popResource(level,target.pos,new ItemStack(material.dropFragment()));
        if (!player.isCreative()) held.mineBlock(level,original,target.pos,player);
        level.levelEvent(2001,target.pos,Block.getId(original));
        player.swing(net.minecraft.world.InteractionHand.MAIN_HAND,true);
        // A completed tile can leave a fractional tick of work. Keep that
        // only for the next tile of this parent, never a new mining session.
        if (remainder != 0) {
            p.amount = carry;
            p.carryParent = target.pos;
        }
        p.tool = player.getMainHandItem().copy(); // normal durability wear is not a tool swap
        p.target = null;
    }
    static Target select(Player player, int mode) {
        if (mode == 2) {
            Target target = smart(player);
            if (target != null) return target;
        }
        return precision(player);
    }
    private static Target precision(Player player) {
        Vec3 eye = player.getEyePosition(), look = player.getLookAngle();
        return hit(player,eye,eye.add(look.scale(player.blockInteractionRange())));
    }
    private static Target hit(Player player, Vec3 from, Vec3 to) {
        Level level = player.level();
        BlockHitResult result = level.clip(new ClipContext(from,to,ClipContext.Block.OUTLINE,ClipContext.Fluid.NONE,player));
        if (result.getType() != HitResult.Type.BLOCK) return null;
        BlockPos pos = result.getBlockPos();
        BlockState state = level.getBlockState(pos);
        if (SubdivisionMining.Material.of(state) == null) return null;
        // Resolve the actual occupied half-cube by clipping against each cell.
        // The vanilla outline clip above still stops rays at intervening blocks.
        int mask = TileBlock.mask(state);
        int best = -1;
        double nearest = Double.POSITIVE_INFINITY;
        for (int bit = 0; bit < 8; bit++) {
            if ((mask & (1 << bit)) == 0) continue;
            BlockHitResult cell = TileBlock.SHAPES[1 << bit].clip(from,to,pos);
            if (cell == null) continue;
            double distance = from.distanceToSqr(cell.getLocation());
            if (distance < nearest) { nearest = distance; best = bit; }
        }
        return best < 0 ? null : new Target(pos,best,state);
    }
    private static Target smart(Player player) {
        Vec3 eye = player.getEyePosition(), look = player.getLookAngle();
        if (Math.abs(look.y) > .72) return precision(player);
        Direction direction = Direction.getNearest(look.x,0,look.z);
        boolean alongX = direction.getAxis() == Direction.Axis.X;
        int sign = direction.getAxisDirection().getStep();
        int start = (int)Math.floor((alongX ? player.getX() : player.getZ()) * 2);
        int lateral = (int)Math.floor((alongX ? player.getZ() : player.getX()) * 2 - .5);
        int feet = (int)Math.floor(player.getY() * 2 + .0001);
        double range = player.blockInteractionRange();
        // Nearest plane first. Standing clearance is four tiles until player scaling is introduced.
        for (int depth = 0; depth <= Math.ceil(range * 2); depth++) {
            int forward = start + sign * depth;
            for (int height = 0; height < 4; height++) for (int width = 0; width < 2; width++) {
                int x = alongX ? forward : lateral + width;
                int z = alongX ? lateral + width : forward;
                int y = feet + height;
                Vec3 center = new Vec3((x+.5)/2,(y+.5)/2,(z+.5)/2);
                if (eye.distanceToSqr(center) > range*range) continue;
                BlockPos pos = BlockPos.containing(center);
                BlockState state = player.level().getBlockState(pos);
                if (SubdivisionMining.Material.of(state) == null) continue;
                int bit = Math.floorMod(x,2) | Math.floorMod(y,2)<<1 | Math.floorMod(z,2)<<2;
                if ((TileBlock.mask(state) & (1<<bit)) == 0) continue;
                Target actual = hit(player,eye,center);
                if (actual != null && actual.pos.equals(pos) && actual.bit == bit) return actual;
            }
        }
        return null;
    }
}
