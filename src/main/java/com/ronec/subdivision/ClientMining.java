package com.ronec.subdivision;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.core.BlockPos;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.RenderType;
import net.neoforged.neoforge.client.event.RenderHighlightEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;

@EventBusSubscriber(modid=SubdivisionMining.ID,value=Dist.CLIENT)
public final class ClientMining {
    private static int mode = 0;
    private static int sentMode = 0;
    private static final KeyMapping MODE = new KeyMapping("key.subdivisionmining.mode",InputConstants.Type.KEYSYM,GLFW.GLFW_KEY_B,"key.categories.subdivisionmining");
    @EventBusSubscriber(modid=SubdivisionMining.ID,value=Dist.CLIENT,bus=EventBusSubscriber.Bus.MOD)
    public static class ModEvents {
        @SubscribeEvent public static void register(RegisterKeyMappingsEvent event) { event.register(MODE); }
    }
    @SubscribeEvent public static void onAttack(InputEvent.InteractionKeyMappingTriggered event) {
        Minecraft mc = Minecraft.getInstance();
        if (mode != 0 && event.isAttack() && mc.hitResult != null && mc.hitResult.getType() != HitResult.Type.ENTITY) {
            event.setCanceled(true);
            event.setSwingHand(false);
        }
    }
    private record Preview(BlockPos pos, int bit, boolean placing) {}
    private static Preview preview(Minecraft mc) {
        if (mc.player == null || mc.level == null || mc.options.hideGui || mc.player.isSpectator()) return null;
        if (!mc.options.keyAttack.isDown() && mc.hitResult instanceof BlockHitResult hit && hit.getType() == HitResult.Type.BLOCK) {
            for (var hand : net.minecraft.world.InteractionHand.values()) {
                if (mc.player.getItemInHand(hand).getItem() instanceof FragmentItem fragment) {
                    var target = FragmentItem.placement(mc.level,hit.getBlockPos(),hit.getLocation(),hit.getDirection(),fragment.material);
                    if (target != null && !mc.level.isOutsideBuildHeight(target.pos())
                        && mc.level.getWorldBorder().isWithinBounds(target.pos())
                        && mc.level.isUnobstructed(null,TileBlock.SHAPES[1 << target.bit()].move(target.pos().getX(),target.pos().getY(),target.pos().getZ())))
                        return new Preview(target.pos(),target.bit(),true);
                }
            }
        }
        if (mode == 0 || (mc.hitResult != null && mc.hitResult.getType() == HitResult.Type.ENTITY)) return null;
        var target = MiningEngine.select(mc.player,mode);
        return target == null ? null : new Preview(target.pos(),target.bit(),false);
    }
    private static void draw(Preview p, PoseStack pose, VertexConsumer lines, Vec3 cam) {
        double x = p.pos.getX() + (p.bit & 1)*.5 - cam.x;
        double y = p.pos.getY() + ((p.bit >> 1)&1)*.5 - cam.y;
        double z = p.pos.getZ() + ((p.bit >> 2)&1)*.5 - cam.z;
        double pad = .002;
        // Bright yellow for the exact mining target or the empty placement cell.
        LevelRenderer.renderLineBox(pose,lines,x-pad,y-pad,z-pad,x+.5+pad,y+.5+pad,z+.5+pad,
            1f,p.placing ? .95f : .82f,.08f,1f);
    }
    @SubscribeEvent public static void highlight(RenderHighlightEvent.Block event) {
        Preview p = preview(Minecraft.getInstance());
        if (p == null) return;
        event.setCanceled(true);
        // Draw independently of the vanilla block-outline event in the level stage.
    }
    @SubscribeEvent public static void highlightWithoutVanillaHit(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS) return;
        Minecraft mc = Minecraft.getInstance();
        // Smart targeting can be off the crosshair, or have no vanilla block hit at all.
        Preview p = preview(mc);
        if (p == null) return;
        var buffers = mc.renderBuffers().bufferSource();
        draw(p,event.getPoseStack(),buffers.getBuffer(RenderType.lines()),event.getCamera().getPosition());
        buffers.endBatch(RenderType.lines());
    }
    @SubscribeEvent public static void tick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) { sentMode = 0; return; }
        if (mc.screen == null) while (MODE.consumeClick()) {
            mode = (mode + 1) % 3;
            mc.player.displayClientMessage(Component.translatable("mode.subdivisionmining."+mode),true);
        }
        int active = mc.screen == null && !mc.player.isSpectator() && mode != 0
            && mc.options.keyAttack.isDown()
            && (mc.hitResult == null || mc.hitResult.getType() != HitResult.Type.ENTITY) ? mode : 0;
        if (active != 0 || sentMode != 0) PacketDistributor.sendToServer(new MiningRequest(active));
        sentMode = active;
    }
}
