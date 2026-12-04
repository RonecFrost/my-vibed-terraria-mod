package com.ronec.vibedterraria.mixin;
import com.ronec.vibedterraria.ClientSmart;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.state.level.BlockOutlineRenderState;
import net.minecraft.client.renderer.state.level.LevelRenderState;
import net.minecraft.world.phys.shapes.Shapes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LevelRenderer.class)
public abstract class OutlineMixin {
    @Unique private BlockOutlineRenderState vibed$previous;
    @Unique private boolean vibed$changed;
    @Inject(method="renderBlockOutline",at=@At("HEAD"))
    private void vibed$outline(MultiBufferSource.BufferSource buffers,PoseStack pose,boolean translucent,LevelRenderState state,CallbackInfo ci) {
        vibed$changed=false;
        Minecraft mc=Minecraft.getInstance();
        if(mc.options.hideGui) return;
        var hit=ClientSmart.select(mc,mc.hitResult);
        if(hit==null)return;
        vibed$previous=state.blockOutlineRenderState;
        state.blockOutlineRenderState=new BlockOutlineRenderState(hit.getBlockPos(),false,false,Shapes.block(),java.util.List.of());
        vibed$changed=true;
    }
    @ModifyVariable(method="renderHitOutline",at=@At("HEAD"),argsOnly=true,ordinal=0)
    private int vibed$color(int color) { return vibed$changed ? 0xFFFFD83D : color; }
    @Inject(method="renderBlockOutline",at=@At("RETURN"))
    private void vibed$restore(MultiBufferSource.BufferSource buffers,PoseStack pose,boolean translucent,LevelRenderState state,CallbackInfo ci) {
        if(vibed$changed)state.blockOutlineRenderState=vibed$previous;
        vibed$previous=null;vibed$changed=false;
    }
}
