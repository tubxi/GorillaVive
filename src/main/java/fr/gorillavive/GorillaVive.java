package fr.gorillavive;

import net.fabricmc.api.ClientModInitializer;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;
import org.vivecraft.client_vr.gameplay.VRPlayer;

public class GorillaVive implements ClientModInitializer {
    public static final String ID = "gorillavive";
    private static final GorillaLocomotion LOCOMOTION = new GorillaLocomotion();

    public static boolean isLocomotionActive() {
        return LOCOMOTION.isActive();
    }

    public static void onTurn(Minecraft mc) {
        LOCOMOTION.turn(mc);
    }

    public static void onTickData(VRPlayer vr, boolean post) {
        LOCOMOTION.tickData(vr, post);
    }

    public static void onPreRender(VRPlayer vr) {
        LOCOMOTION.liveRender(vr);
    }

    public static Vec3 ghostHandOffset(int controller) {
        return LOCOMOTION.ghostOffset(controller);
    }

    public static void onFrame(Minecraft mc) {
        LOCOMOTION.frame(mc);
    }

    public static void renderDebugBoxes() {
        LOCOMOTION.renderDebugBoxes();
    }

    @Override
    public void onInitializeClient() {
        GorillaConfig.load();
        GorillaClientNet.init();
    }
}
