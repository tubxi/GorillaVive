package fr.gorillavive.mixin;

import fr.gorillavive.GorillaVive;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.phys.Vec3;
import org.vivecraft.client_vr.gameplay.VRPlayer;

@Mixin(value = VRPlayer.class, remap = false)
public abstract class VRPlayerMixin {
    @Inject(method = "postPoll", at = @At("TAIL"), require = 0)
    private void gorillavive$turn(CallbackInfo ci) {
        GorillaVive.onTurn(Minecraft.getInstance());
    }

    @WrapOperation(method = "postTick",
            at = @At(value = "INVOKE",
                    target = "Lorg/vivecraft/client_vr/gameplay/VRPlayer;rotateOriginAround(FLnet/minecraft/world/phys/Vec3;)V"),
            require = 0)
    private void gorillavive$skipTickRotation(VRPlayer instance, float degrees, Vec3 pivot, Operation<Void> original) {
        if (GorillaVive.isLocomotionActive()) {
            return;
        }
        original.call(instance, degrees, pivot);
    }

    @Inject(method = "doPlayerMoveInRoom", at = @At("HEAD"), cancellable = true, require = 0)
    private void gorillavive$noRoomMove(LocalPlayer player, CallbackInfo ci) {
        if (GorillaVive.isLocomotionActive()) {
            ci.cancel();
        }
    }

    @Inject(method = "preTick", at = @At("TAIL"), require = 0)
    private void gorillavive$preTickData(CallbackInfo ci) {
        GorillaVive.onTickData((VRPlayer) (Object) this, false);
    }

    @Inject(method = "postTick", at = @At("TAIL"), require = 0)
    private void gorillavive$postTickData(CallbackInfo ci) {
        GorillaVive.onTickData((VRPlayer) (Object) this, true);
    }

    @Inject(method = "preRender", at = @At("HEAD"), require = 0)
    private void gorillavive$liveRender(float partialTick, CallbackInfo ci) {
        GorillaVive.onPreRender((VRPlayer) (Object) this);
    }
}
