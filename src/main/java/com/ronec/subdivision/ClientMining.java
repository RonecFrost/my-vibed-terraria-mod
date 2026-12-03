package com.ronec.subdivision;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.HitResult;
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
    @SubscribeEvent public static void tick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null || mc.screen != null) return;
        while (MODE.consumeClick()) {
            mode = (mode + 1) % 3;
            mc.player.displayClientMessage(Component.translatable("mode.subdivisionmining."+mode),true);
        }
        if (mode != 0 && mc.options.keyAttack.isDown() && mc.hitResult != null
            && mc.hitResult.getType() != HitResult.Type.ENTITY)
            PacketDistributor.sendToServer(new MiningRequest(mode));
    }
}
