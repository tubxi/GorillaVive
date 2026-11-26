package fr.gorillavive.mixin;

import fr.gorillavive.GorillaVive;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LivingEntity.class)
public abstract class LivingEntityMixin {
    @Inject(method = "travel", at = @At("HEAD"), cancellable = true)
    private void gorillavive$cancelTravel(Vec3 travelVector, CallbackInfo ci) {
        if ((Object) this instanceof LocalPlayer && GorillaVive.isLocomotionActive()) {
            ci.cancel();
        }
    }
}
