package fr.gorillavive.mixin;

import fr.gorillavive.GorillaVive;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = Minecraft.class, priority = 500)
public abstract class MinecraftFrameMixin {
    @Inject(method = "renderFrame",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/client/renderer/GameRenderer;update(Lnet/minecraft/client/DeltaTracker;)V"))
    private void gorillavive$frame(CallbackInfo ci) {
        GorillaVive.onFrame((Minecraft) (Object) this);
    }
}
