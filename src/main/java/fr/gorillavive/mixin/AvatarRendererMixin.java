package fr.gorillavive.mixin;

import fr.gorillavive.GorillaClientNet;
import fr.gorillavive.GorillaVive;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.world.entity.Avatar;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = AvatarRenderer.class, priority = 500)
public abstract class AvatarRendererMixin {
    @Inject(method = "extractRenderState(Lnet/minecraft/world/entity/Avatar;Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;F)V",
            at = @At("TAIL"), require = 0)
    private void gorillavive$keepUpright(Avatar entity, AvatarRenderState state, float partialTick, CallbackInfo ci) {
        boolean me = entity instanceof LocalPlayer && GorillaVive.isLocomotionActive();
        boolean other = !(entity instanceof LocalPlayer) && GorillaClientNet.isRemoteGorilla(entity.getUUID());
        if (me || other) {
            state.swimAmount = 0.0F;
            state.isVisuallySwimming = false;
        }
    }
}
