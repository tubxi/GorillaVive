package fr.gorillavive.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import fr.gorillavive.GorillaVive;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.vivecraft.client.ClientVRPlayers;

@Mixin(value = ClientVRPlayers.class, remap = false)
public abstract class ClientVRPlayersMixin {
    @WrapOperation(method = "getMainPlayerRotInfo",
            at = @At(value = "INVOKE",
                    target = "Lorg/vivecraft/client_vr/render/helpers/RenderHelper;getControllerRenderPos(I)Lnet/minecraft/world/phys/Vec3;"),
            require = 0)
    private static Vec3 gorillavive$ghostHand(int controller, Operation<Vec3> original) {
        return original.call(controller).add(GorillaVive.ghostHandOffset(controller));
    }
}
