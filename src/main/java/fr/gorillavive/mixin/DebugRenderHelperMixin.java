package fr.gorillavive.mixin;

import fr.gorillavive.GorillaVive;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.vivecraft.client_vr.render.helpers.DebugRenderHelper;

@Mixin(value = DebugRenderHelper.class, remap = false)
public abstract class DebugRenderHelperMixin {
    @Inject(method = "extractDebug", at = @At("TAIL"), require = 0)
    private static void gorillavive$boxes(float partialTick, CallbackInfo ci) {
        GorillaVive.renderDebugBoxes();
    }
}
