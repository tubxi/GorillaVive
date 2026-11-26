package fr.gorillavive.mixin;

import fr.gorillavive.GorillaVive;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Player.class)
public abstract class PlayerMixin {
    @Inject(method = "updatePlayerPose", at = @At("HEAD"), cancellable = true)
    private void gorillavive$forceCrawlPose(CallbackInfo ci) {
        if ((Object) this instanceof LocalPlayer player && GorillaVive.isLocomotionActive()) {
            player.setPose(Pose.SWIMMING);
            ci.cancel();
        }
    }
}
