package com.ronec.vibedterraria;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.level.block.BreakBlockEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import java.util.WeakHashMap;

@EventBusSubscriber(modid=VibedTerraria.ID)
public final class PlayerRules {
    private static final WeakHashMap<ServerPlayer,Vec3> LAST_SAFE=new WeakHashMap<>();
    public static boolean strip(Level level) {
        return level.dimension().equals(Level.OVERWORLD) && level.getMinY()==StripBounds.MIN_Y && level.getHeight()==StripBounds.HEIGHT;
    }
    private static void set(ServerPlayer p,Holder<Attribute> attr,double value) {
        var a=p.getAttribute(attr);
        if (a!=null && Math.abs(a.getBaseValue()-value)>0.00001) a.setBaseValue(value);
    }
    @SubscribeEvent public static void tick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer p)) return;
        if (!strip(p.level())) { LAST_SAFE.remove(p); return; }
        // 1.65 x vanilla 1.8-block standing height = 2.97 blocks.
        set(p,Attributes.SCALE,1.65);
        set(p,Attributes.STEP_HEIGHT,0.98);
        set(p,Attributes.MOVEMENT_SPEED,.165);
        set(p,Attributes.BLOCK_INTERACTION_RANGE,7.0);
        set(p,Attributes.ENTITY_INTERACTION_RANGE,4.8);
        set(p,Attributes.JUMP_STRENGTH,.54);
        set(p,Attributes.SAFE_FALL_DISTANCE,5);
        if (p.isSpectator()) return;
        double x=p.getX(),y=p.getY(),z=p.getZ();
        boolean horizontal=x>=StripBounds.MIN_X+.5 && x<=StripBounds.MAX_X-.5
            && z>=StripBounds.MIN_Z+.5 && z<=StripBounds.MAX_Z-.5;
        if (horizontal && y>=StripBounds.MIN_Y && y<StripBounds.WORLD_TOP-3) {
            LAST_SAFE.put(p,new Vec3(x,y,z)); return;
        }
        Vec3 safe=LAST_SAFE.get(p);
        if (safe==null) {
            int surface=p.level().getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,0,0);
            safe=new Vec3(.5,Math.max(64,surface)+1,.5);
        }
        p.teleportTo(safe.x,safe.y,safe.z);
        p.setDeltaMovement(Vec3.ZERO);
    }
    @SubscribeEvent public static void rightClick(PlayerInteractEvent.RightClickBlock event) {
        if (!strip(event.getLevel())) return;
        BlockPos pos=event.getPos();
        if (event.getLevel().getBlockState(pos).is(Blocks.BARRIER) ||
            (event.getItemStack().getItem() instanceof net.minecraft.world.item.BlockItem &&
             !StripBounds.canBuild(pos.relative(event.getFace()).getX(),pos.relative(event.getFace()).getY(),pos.relative(event.getFace()).getZ()))) {
            event.setCancellationResult(InteractionResult.FAIL);
            event.setCanceled(true);
        }
    }
    @SubscribeEvent public static void place(BlockEvent.EntityPlaceEvent event) {
        if (!(event.getLevel() instanceof Level level) || !strip(level)) return;
        var pos=event.getPos();
        if (!StripBounds.canBuild(pos.getX(),pos.getY(),pos.getZ()) || event.getPlacedAgainst().is(Blocks.BARRIER)) event.setCanceled(true);
    }
    @SubscribeEvent public static void breakBlock(BreakBlockEvent event) {
        if (!strip(event.getPlayer().level())) return;
        if (event.getState().is(Blocks.BARRIER) || !StripBounds.inside(event.getPos().getX(),event.getPos().getZ())) event.setCanceled(true);
    }
}
