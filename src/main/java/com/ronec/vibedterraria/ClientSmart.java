package com.ronec.vibedterraria;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import org.lwjgl.glfw.GLFW;

@EventBusSubscriber(modid=VibedTerraria.ID,value=Dist.CLIENT)
public final class ClientSmart {
    private static final KeyMapping TOGGLE=new KeyMapping("key.vibedterraria.smart",GLFW.GLFW_KEY_B,KeyMapping.Category.GAMEPLAY);
    public static boolean enabled=false;
    @SubscribeEvent public static void register(RegisterKeyMappingsEvent event) { event.register(TOGGLE); }
    @SubscribeEvent public static void tick(ClientTickEvent.Post event) {
        var mc=Minecraft.getInstance();
        if(mc.player==null || mc.level==null || mc.screen!=null) return;
        while(TOGGLE.consumeClick()) {
            enabled=!enabled;
            mc.player.displayClientMessage(Component.literal(enabled?"Smart mining: ON":"Smart mining: OFF"),true);
        }
    }
    public static BlockHitResult select(Minecraft mc,HitResult original) {
        if(!enabled || mc.player==null || mc.level==null || mc.player.isSpectator() || mc.screen!=null ||
            (original!=null && original.getType()==HitResult.Type.ENTITY)) return null;
        var player=mc.player;
        Vec3 eye=player.getEyePosition(),look=player.getLookAngle();
        double reach=player.blockInteractionRange();
        // Steep aiming uses normal crosshair selection. Horizontal smart mining
        // opens a two-wide, three-high tunnel around the player's current feet.
        if(Math.abs(look.y)>.7) return valid(mc,original);
        Direction direction=Direction.getNearest(look.x,0,look.z);
        boolean alongX=direction.getAxis()==Direction.Axis.X;
        int sign=direction.getAxisDirection().getStep();
        int start=(int)Math.floor(alongX?player.getX():player.getZ());
        // A centered player fits one tile, but two-wide tunnels allow comfortable movement.
        double side=alongX?player.getZ():player.getX();
        int lateral=(int)Math.floor(side-.5);
        int feet=(int)Math.floor(player.getY()+.001);
        for(int depth=1;depth<=Math.ceil(reach)+1;depth++) {
            int forward=start+depth*sign;
            for(int h=0;h<3;h++) for(int w=0;w<2;w++) {
                BlockPos pos=new BlockPos(alongX?forward:lateral+w,feet+h,alongX?lateral+w:forward);
                var state=mc.level.getBlockState(pos);
                if(state.isAir() || state.is(Blocks.BARRIER) || state.getDestroySpeed(mc.level,pos)<0) continue;
                Vec3 center=Vec3.atCenterOf(pos);
                if(eye.distanceToSqr(center)>reach*reach) continue;
                var hit=mc.level.clip(new ClipContext(eye,center,ClipContext.Block.OUTLINE,ClipContext.Fluid.NONE,player));
                if(hit.getType()==HitResult.Type.BLOCK && hit.getBlockPos().equals(pos)) return hit;
            }
        }
        return valid(mc,original);
    }
    private static BlockHitResult valid(Minecraft mc,HitResult hit) {
        if(!(hit instanceof BlockHitResult block) || block.getType()!=HitResult.Type.BLOCK) return null;
        var state=mc.level.getBlockState(block.getBlockPos());
        return !state.isAir() && !state.is(Blocks.BARRIER) && state.getDestroySpeed(mc.level,block.getBlockPos())>=0?block:null;
    }
}
