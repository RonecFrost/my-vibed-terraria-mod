package com.ronec.vibedterraria.mixin;
import com.ronec.vibedterraria.ClientSmart;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.HitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Minecraft.class)
public abstract class MinecraftMiningMixin {
    @Unique private HitResult vibed$original;
    @Unique private boolean vibed$changed;
    @Unique private void vibed$select() {
        Minecraft mc=(Minecraft)(Object)this;
        vibed$original=mc.hitResult;
        var target=ClientSmart.select(mc,mc.hitResult);
        vibed$changed=target!=null;
        if(vibed$changed) mc.hitResult=target;
    }
    @Unique private void vibed$restore() {
        if(vibed$changed) ((Minecraft)(Object)this).hitResult=vibed$original;
        vibed$changed=false; vibed$original=null;
    }
    @Inject(method="startAttack",at=@At("HEAD"))
    private void vibed$start(CallbackInfoReturnable<Boolean> ci){vibed$select();}
    @Inject(method="startAttack",at=@At("RETURN"))
    private void vibed$endStart(CallbackInfoReturnable<Boolean> ci){vibed$restore();}
    @Inject(method="continueAttack",at=@At("HEAD"))
    private void vibed$continue(boolean down,CallbackInfo ci){if(down)vibed$select();}
    @Inject(method="continueAttack",at=@At("RETURN"))
    private void vibed$endContinue(boolean down,CallbackInfo ci){vibed$restore();}
}
