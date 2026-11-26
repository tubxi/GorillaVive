package fr.gorillavive.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import fr.gorillavive.GorillaConfig;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.vivecraft.client_vr.gameplay.trackers.SwingTracker;

@Mixin(value = SwingTracker.class, remap = false)
public abstract class SwingTrackerMixin {
    @ModifyExpressionValue(method = "activeProcess",
            at = @At(value = "FIELD",
                    target = "Lorg/vivecraft/client_vr/settings/VRSettings;blockCollision:Z"),
            require = 0)
    private boolean gorillavive$noBareHandMining(boolean original, @Local(ordinal = 0) ItemStack itemstack) {
        if (original && GorillaConfig.enabled && !GorillaConfig.handMining && itemstack.isEmpty()) {
            return false;
        }
        return original;
    }
}
