package fr.gorillavive.mixin;

import fr.gorillavive.GorillaVive;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = LocalPlayer.class, priority = 500)
public abstract class LocalPlayerMoveMixin {
    @Inject(method = "move", at = @At("HEAD"), cancellable = true)
    private void gorillavive$blockMove(MoverType type, Vec3 movement, CallbackInfo ci) {
        if (GorillaVive.isLocomotionActive()) {
            ci.cancel();
        }
    }
}
