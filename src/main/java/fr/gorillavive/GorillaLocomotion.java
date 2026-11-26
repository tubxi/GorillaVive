package fr.gorillavive;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gizmos.GizmoStyle;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.joml.Vector3f;
import org.vivecraft.api.client.VRClientAPI;
import org.vivecraft.api.data.VRBodyPart;
import org.vivecraft.api.data.VRBodyPartData;
import org.vivecraft.api.data.VRPose;
import org.vivecraft.client.network.ClientNetworking;
import org.vivecraft.client_vr.ClientDataHolderVR;
import org.vivecraft.client_vr.VRData;
import org.vivecraft.client_vr.gameplay.VRPlayer;
import org.vivecraft.client_vr.render.helpers.DebugRenderHelper;
import org.vivecraft.client_vr.settings.VRSettings;
import org.vivecraft.common.network.packet.c2s.CrawlPayloadC2S;

import java.util.ArrayDeque;
import java.util.Locale;
import java.util.ArrayList;
import java.util.List;

public final class GorillaLocomotion {
    private static float smoothRot = Float.NaN;
    private static float lastTargetRot = Float.NaN;
    private static long lastTargetChangeNanos = 0;
    private static long lastAdvanceNanos = 0;
    private static double rotRate = 0;
    private double headBase = Double.NaN;
    private double lastHeadRoomY = Double.NaN;
    private boolean active;
    private boolean initialized;
    private long lastNanos = 0;

    private Vec3 lastLeft = Vec3.ZERO, lastRight = Vec3.ZERO;
    private boolean wasLeftTouching, wasRightTouching;

    private final ArrayDeque<Vec3> histMoves = new ArrayDeque<>();
    private final ArrayDeque<Double> histDts = new ArrayDeque<>();
    private Vec3 histSum = Vec3.ZERO;
    private double histTime = 0;
    private Vec3 averageVelocity = Vec3.ZERO;

    private Vec3 velocity = Vec3.ZERO;
    private Vec3 pendingFlightMove = Vec3.ZERO;

    private long lastLeftSoundNanos = 0, lastRightSoundNanos = 0;

    private boolean dbgValid;
    private Vec3 dbgLeft = Vec3.ZERO, dbgRight = Vec3.ZERO, dbgHead = Vec3.ZERO;
    private boolean dbgLeftHit, dbgRightHit;
    private AABB dbgBody = null;
    private long frameCounter = 0;
    private long lastDrawKey = -1;

    private long cachedPoseFrame = -1;
    private Vec3 cLeft = Vec3.ZERO, cRight = Vec3.ZERO, cHead = Vec3.ZERO;
    private boolean crawlSent = false;
    private float turnRef = Float.NaN;
    private Boolean savedWalkUpBlocks = null;
    private VRSettings.WeaponCollision savedWeaponCollision = null;
    private Double roomDrop = null;
    private VRSettings.RealisticJump savedRealisticJump = null;
    private Boolean savedRealisticSneak = null;
    private Vec3 ghostMain = Vec3.ZERO, ghostOff = Vec3.ZERO;

    public boolean isActive() {
        return active;
    }

    public void tickData(VRPlayer vr, boolean post) {
        if (!active || vr == null || Float.isNaN(smoothRot)) {
            return;
        }
        VRData live = new VRData(vr.roomOrigin, ClientDataHolderVR.getInstance().vrSettings.walkMultiplier,
                vr.worldScale, liveRotation());
        if (post) {
            vr.vrdata_world_post = live;
        } else {
            vr.vrdata_world_pre = live;
        }
    }

    public void liveRender(VRPlayer vr) {
        turn(Minecraft.getInstance());
        if (!active || vr == null || vr.vrdata_world_post == null) {
            return;
        }
        VRData live = new VRData(vr.roomOrigin, ClientDataHolderVR.getInstance().vrSettings.walkMultiplier,
                vr.vrdata_world_post.worldScale, liveRotation());
        vr.vrdata_world_pre = live;
        vr.vrdata_world_post = live;
    }

    private static float wrapDeg(float d) {
        while (d > 180.0F) d -= 360.0F;
        while (d < -180.0F) d += 360.0F;
        return d;
    }

    private void advanceRotation() {
        long now = System.nanoTime();
        float target = ClientDataHolderVR.getInstance().vrSettings.worldRotation;
        double dt = lastAdvanceNanos == 0 ? 0.0 : Math.min(0.1, (now - lastAdvanceNanos) / 1.0E9);
        lastAdvanceNanos = now;
        if (Float.isNaN(smoothRot) || !active) {
            smoothRot = target;
            lastTargetRot = target;
            lastTargetChangeNanos = now;
            rotRate = 0;
            return;
        }
        float stepDeg = wrapDeg(target - lastTargetRot);
        if (Math.abs(stepDeg) > 1.0E-6F) {
            double since = Math.max(0.005, (now - lastTargetChangeNanos) / 1.0E9);
            rotRate = Math.min(1440.0, Math.abs(stepDeg) / since);
            lastTargetRot = target;
            lastTargetChangeNanos = now;
        }
        float diff = wrapDeg(target - smoothRot);
        float absDiff = Math.abs(diff);
        if (absDiff > 40.0F) {
            smoothRot = target;
            return;
        }
        double speed = Math.max(rotRate, absDiff / 0.05);
        float step = (float) Math.min(absDiff, speed * dt);
        smoothRot = smoothRot + Math.copySign(step, diff);
    }

    private void walkCollide(LocalPlayer player, ClientLevel level, VRPlayer vr, Vec3 roomHead) {
        Vec3 headW = toWorld(vr, roomHead);
        Vec3 want = new Vec3(headW.x - player.getX(), 0.0, headW.z - player.getZ());
        double len2 = want.lengthSqr();
        if (len2 < 1.0E-10 || len2 > 4.0) {
            return;
        }
        AABB box = collisionBox(player);
        Clip c = clipMove(level, box, want);
        Vec3 m;
        if (c.overlap()) {
            m = isFree(level, box.move(want)) ? want : Vec3.ZERO;
        } else {
            m = c.moved();
        }
        m = new Vec3(m.x, 0.0, m.z);
        if (m.lengthSqr() > 1.0E-14) {
            player.setPosRaw(player.getX() + m.x, player.getY(), player.getZ() + m.z);
            player.setBoundingBox(player.getBoundingBox().move(m));
        }
        Vec3 blocked = want.subtract(m);
        if (blocked.lengthSqr() > 1.0E-14) {
            Vec3 o = vr.roomOrigin;
            vr.setRoomOrigin(o.x - blocked.x, o.y, o.z - blocked.z, false);
        }
    }

    public void turn(Minecraft mc) {
        advanceRotation();
        LocalPlayer player = mc.player;
        ClientLevel level = mc.level;
        if (!active || !initialized || Float.isNaN(turnRef) || player == null || level == null) {
            return;
        }
        VRPlayer vr = VRPlayer.get();
        VRPose room = VRClientAPI.instance().getLatestRoomPose();
        if (vr == null || room == null) {
            return;
        }

        float target = smoothRot;
        float deltaDeg = target - turnRef;
        while (deltaDeg > 180.0F) deltaDeg -= 360.0F;
        while (deltaDeg < -180.0F) deltaDeg += 360.0F;
        if (Math.abs(deltaDeg) < 1.0E-6F) {
            turnRef = target;
            return;
        }

        float delta = Mth.DEG_TO_RAD * deltaDeg;
        Vec3 head = toWorld(vr, room.getHead().getPos(), Mth.DEG_TO_RAD * turnRef);
        Vec3 pivot = head;
        if (GorillaConfig.turnAroundHand) {
            if (wasLeftTouching && wasRightTouching) {
                pivot = lastLeft.add(lastRight).scale(0.5);
            } else if (wasLeftTouching) {
                pivot = lastLeft;
            } else if (wasRightTouching) {
                pivot = lastRight;
            }
        }

        Vec3 origin = vr.roomOrigin;
        Vec3 rotatedOrigin = rotateAround(origin, head, delta);
        vr.setRoomOrigin(rotatedOrigin.x, origin.y, rotatedOrigin.z, false);

        Vec3 shift = rotateAround(head, pivot, delta).subtract(head);
        Vec3 moved = Vec3.ZERO;
        if (shift.lengthSqr() > 1.0E-12) {
            moved = applyMove(player, level, vr, shift, GorillaConfig.bodyClip == GorillaConfig.BodyClip.FULL);
        }

        lastLeft = turnedHand(level, lastLeft, head, delta, moved);
        lastRight = turnedHand(level, lastRight, head, delta, moved);
        rotateVelocities(delta);
        turnRef = target;
    }

    private static Vec3 turnedHand(ClientLevel level, Vec3 hand, Vec3 head, float delta, Vec3 moved) {
        Vec3 turned = rotateAround(hand, head, delta).add(moved);
        Sweep s = sweep(level, hand, GorillaConfig.handRadius, turned.subtract(hand), SINGLE_HAND_SLIDE);
        return s.hit && !s.startOverlap ? hand : turned;
    }

    public Vec3 ghostOffset(int controller) {
        if (!active || !GorillaConfig.ghostHands) {
            return Vec3.ZERO;
        }
        return controller == 0 ? ghostMain : controller == 1 ? ghostOff : Vec3.ZERO;
    }

    private void reset() {
        reset(null);
    }

    private void reset(LocalPlayer player) {
        if (crawlSent) {
            crawlSent = false;
            sendCrawl(false);
        }
        if (savedWalkUpBlocks != null) {
            try {
                ClientDataHolderVR.getInstance().vrSettings.walkUpBlocks = savedWalkUpBlocks;
            } catch (Throwable ignored) {
            }
            savedWalkUpBlocks = null;
        }
        if (savedWeaponCollision != null) {
            try {
                ClientDataHolderVR.getInstance().vrSettings.weaponCollision = savedWeaponCollision;
            } catch (Throwable ignored) {
            }
            savedWeaponCollision = null;
        }
        restoreHeightLock();
        if (roomDrop != null) {
            roomDrop = null;
            if (player != null) {
                try {
                    VRPlayer.get().snapRoomOriginToPlayerEntity(player, false, false);
                } catch (Throwable ignored) {
                }
            }
        }
        active = false;
        smoothRot = Float.NaN;
        headBase = Double.NaN;
        lastHeadRoomY = Double.NaN;
        GorillaClientNet.update(false);
        dbgValid = false;
        initialized = false;
        turnRef = Float.NaN;
        velocity = Vec3.ZERO;
        pendingFlightMove = Vec3.ZERO;
        histMoves.clear();
        histDts.clear();
        histSum = Vec3.ZERO;
        histTime = 0;
        averageVelocity = Vec3.ZERO;
        wasLeftTouching = wasRightTouching = false;
        ghostMain = ghostOff = Vec3.ZERO;
    }

    private static boolean eligible(LocalPlayer p) {
        return !p.isPassenger()
                && !p.isSpectator()
                && !p.isDeadOrDying()
                && !p.getAbilities().flying
                && !p.isFallFlying()
                && !p.isInWater()
                && !p.isInLava()
                && !p.onClimbable();
    }

    public void frame(Minecraft mc) {
        frameCounter++;
        long now = System.nanoTime();
        double dt = lastNanos == 0 ? 1.0 / 90.0 : (now - lastNanos) / 1.0E9;
        lastNanos = now;
        dt = Math.max(0.001, Math.min(0.05, dt));

        LocalPlayer player = mc.player;
        ClientLevel level = mc.level;
        if (player == null || level == null) {
            reset();
            return;
        }
        if (mc.isPaused()) {
            return;
        }
        if (!GorillaConfig.enabled) {
            reset(player);
            return;
        }

        VRClientAPI api = VRClientAPI.instance();
        if (!api.isVRActive() || api.isSeated() || !eligible(player)) {
            reset(player);
            return;
        }
        VRPlayer vr = VRPlayer.get();
        VRPose room = api.getLatestRoomPose();
        if (vr == null || (vr.vrdata_world_pre == null && vr.vrdata_world_post == null) || room == null) {
            reset();
            return;
        }

        if (savedWalkUpBlocks == null) {
            savedWalkUpBlocks = ClientDataHolderVR.getInstance().vrSettings.walkUpBlocks;
        }

        ClientDataHolderVR.getInstance().vrSettings.walkUpBlocks = false;

        if (savedWeaponCollision == null) {
            savedWeaponCollision = ClientDataHolderVR.getInstance().vrSettings.weaponCollision;
        }

        if (GorillaConfig.lockBodyHeight) {
            applyHeightLock();
        } else {
            restoreHeightLock();
        }

        if (roomDrop == null) {
            roomDrop = computeRoomDrop(api, room);
        }

        if (Float.isNaN(turnRef)) {
            turnRef = ClientDataHolderVR.getInstance().vrSettings.worldRotation;
        }

        turn(mc);
        if (!crawlSent) {
            crawlSent = sendCrawl(true);
        }
        syncRoomOriginY(player, vr, room.getHead().getPos().y * frameData(vr).worldScale, dt);
        walkCollide(player, level, vr, room.getHead().getPos());
        unstick(player, level, vr);

        Vec3 head = toWorld(vr, room.getHead().getPos());
        Vec3 leftTarget = handPosition(vr, room, true, head);
        Vec3 rightTarget = handPosition(vr, room, false, head);

        if (!initialized) {
            lastLeft = leftTarget;
            lastRight = rightTarget;
            initialized = true;
        }

        final double handR = GorillaConfig.handRadius;
        final double precision = 0.995;

        Vec3 gravityBias = new Vec3(0, -2.0 * GorillaConfig.gravity * dt * dt, 0);

        boolean leftColliding = false;
        boolean rightColliding = false;
        Vec3 firstLeft = Vec3.ZERO;
        Vec3 firstRight = Vec3.ZERO;

        Sweep s = sweep(level, lastLeft, handR, leftTarget.subtract(lastLeft).add(gravityBias), SINGLE_HAND_SLIDE);
        Vec3 leftContactPos = s.end;
        if (s.startOverlap) {
            lastLeft = leftTarget;
            wasLeftTouching = false;
        } else if (s.hit) {
            firstLeft = wasLeftTouching ? lastLeft.subtract(leftTarget) : s.end.subtract(leftTarget);
            velocity = Vec3.ZERO;
            leftColliding = true;
        } else if (wasLeftTouching && gripNear(level, leftTarget, handR)) {
            firstLeft = lastLeft.subtract(leftTarget);
            velocity = Vec3.ZERO;
            leftColliding = true;
        }

        s = sweep(level, lastRight, handR, rightTarget.subtract(lastRight).add(gravityBias), SINGLE_HAND_SLIDE);
        Vec3 rightContactPos = s.end;
        if (s.startOverlap) {
            lastRight = rightTarget;
            wasRightTouching = false;
        } else if (s.hit) {
            firstRight = wasRightTouching ? lastRight.subtract(rightTarget) : s.end.subtract(rightTarget);
            velocity = Vec3.ZERO;
            rightColliding = true;
        } else if (wasRightTouching && gripNear(level, rightTarget, handR)) {
            firstRight = lastRight.subtract(rightTarget);
            velocity = Vec3.ZERO;
            rightColliding = true;
        }

        boolean leftIsMainHand = room.isLeftHanded();
        if (leftColliding && !wasLeftTouching) {
            lastLeftSoundNanos = onContact(level, api, leftContactPos,
                    leftIsMainHand ? VRBodyPart.MAIN_HAND : VRBodyPart.OFF_HAND, lastLeftSoundNanos);
        }
        if (rightColliding && !wasRightTouching) {
            lastRightSoundNanos = onContact(level, api, rightContactPos,
                    leftIsMainHand ? VRBodyPart.OFF_HAND : VRBodyPart.MAIN_HAND, lastRightSoundNanos);
        }

        boolean bothHolding = (leftColliding || wasLeftTouching) && (rightColliding || wasRightTouching);
        Vec3 bodyMovement = bothHolding
                ? firstLeft.add(firstRight).scale(0.5)
                : firstLeft.add(firstRight);

        if (bodyMovement.lengthSqr() > 0) {
            Sweep hs = sweep(level, head, GorillaConfig.headRadius, bodyMovement, GorillaConfig.slideFactor);
            if (hs.hit && !hs.startOverlap) {
                bodyMovement = hs.end.subtract(head);
            }
        }

        Vec3 handMove = Vec3.ZERO;
        boolean pullBlocked = false;
        if (bodyMovement.lengthSqr() > 1.0E-12) {
            handMove = applyMove(player, level, vr, bodyMovement, GorillaConfig.bodyClip == GorillaConfig.BodyClip.FULL);
            pullBlocked = handMove.distanceTo(bodyMovement) > 1.0E-4;

            head = head.add(handMove);
            leftTarget = leftTarget.add(handMove);
            rightTarget = rightTarget.add(handMove);
        }

        double finalSlide = ((leftColliding || wasLeftTouching) && (rightColliding || wasRightTouching))
                ? GorillaConfig.slideFactor : SINGLE_HAND_SLIDE;
        s = sweep(level, lastLeft, handR, leftTarget.subtract(lastLeft), finalSlide);
        if (s.hit && !s.startOverlap) {
            lastLeft = s.end;
            leftColliding = true;
        } else {
            lastLeft = leftTarget;
        }
        s = sweep(level, lastRight, handR, rightTarget.subtract(lastRight), finalSlide);
        if (s.hit && !s.startOverlap) {
            lastRight = s.end;
            rightColliding = true;
        } else {
            lastRight = rightTarget;
        }

        Vec3 leftGhost = lastLeft.subtract(leftTarget);
        Vec3 rightGhost = lastRight.subtract(rightTarget);
        ghostMain = leftIsMainHand ? leftGhost : rightGhost;
        ghostOff = leftIsMainHand ? rightGhost : leftGhost;

        storeVelocity(handMove.add(pendingFlightMove), dt);

        if (leftColliding || rightColliding) {
            double speed = averageVelocity.length();
            if (speed > GorillaConfig.velocityLimit) {
                if (speed * GorillaConfig.jumpMultiplier > GorillaConfig.maxJumpSpeed) {
                    velocity = averageVelocity.normalize().scale(GorillaConfig.maxJumpSpeed);
                } else {
                    velocity = averageVelocity.scale(GorillaConfig.jumpMultiplier);
                }
            }
        }

        if (leftColliding
                && leftTarget.distanceTo(lastLeft) > GorillaConfig.unStickDistance
                && !sweep(level, head, handR * precision, leftTarget.subtract(head), 1.0).hit) {
            lastLeft = leftTarget;
            leftColliding = false;
        }
        if (rightColliding
                && rightTarget.distanceTo(lastRight) > GorillaConfig.unStickDistance
                && !sweep(level, head, handR * precision, rightTarget.subtract(head), 1.0).hit) {
            lastRight = rightTarget;
            rightColliding = false;
        }

        wasLeftTouching = leftColliding;
        wasRightTouching = rightColliding;

        boolean holding = (leftColliding || rightColliding) && velocity.lengthSqr() < 1.0E-10;
        pendingFlightMove = Vec3.ZERO;
        if (!holding) {
            integrate(player, level, vr, dt);
        }

        boolean suppressSwing = false;
        if (GorillaConfig.swingMode != GorillaConfig.SwingMode.NEVER && (leftColliding || rightColliding)) {
            boolean leftIsMain = room.isLeftHanded();
            InteractionHand leftHand = leftIsMain ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND;
            InteractionHand rightHand = leftIsMain ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND;
            boolean emptyOnly = GorillaConfig.swingMode == GorillaConfig.SwingMode.EMPTY_HAND;
            if (leftColliding && (!emptyOnly || player.getItemInHand(leftHand).isEmpty())
                    && !mobNear(level, player, leftTarget)) {
                suppressSwing = true;
            }
            if (rightColliding && (!emptyOnly || player.getItemInHand(rightHand).isEmpty())
                    && !mobNear(level, player, rightTarget)) {
                suppressSwing = true;
            }
        }

        VRSettings.WeaponCollision base = savedWeaponCollision;
        if (base == VRSettings.WeaponCollision.AUTO && GorillaConfig.creativeSwing) {
            base = VRSettings.WeaponCollision.ON;
        }
        ClientDataHolderVR.getInstance().vrSettings.weaponCollision =
                suppressSwing ? VRSettings.WeaponCollision.OFF : base;

        dbgLeft = leftTarget;
        dbgRight = rightTarget;
        dbgHead = head;
        dbgBody = collisionBox(player);
        dbgLeftHit = leftColliding;
        dbgRightHit = rightColliding;
        dbgValid = true;

        if (GorillaConfig.debug) {
            showDebug(Component.translatable("gorillavive.debug.status",
                    Component.translatable(leftColliding ? "gorillavive.debug.contact" : "gorillavive.debug.none"),
                    Component.translatable(rightColliding ? "gorillavive.debug.contact" : "gorillavive.debug.none"),
                    String.format(Locale.ROOT, "%.1f", velocity.length()),
                    String.format(Locale.ROOT, "%.2f", roomDrop == null ? 0.0 : roomDrop),
                    Component.translatable(suppressSwing ? "gorillavive.debug.hits_off" : "gorillavive.debug.hits_on"),
                    Component.translatable(crawlStatusKey()),
                    Component.translatable(pullBlocked ? "gorillavive.debug.pull_blocked" : "gorillavive.debug.pull_ok")));
        }

        syncRenderOrigins(vr, head);

        player.resetFallDistance();
        player.setDeltaMovement(Vec3.ZERO);
        GorillaClientNet.update(true);
        active = true;
    }

    private static long onContact(ClientLevel level, VRClientAPI api, Vec3 pos, VRBodyPart hand, long lastNanos) {
        long now = System.nanoTime();
        if (now - lastNanos < 150_000_000L) return lastNanos;

        if (GorillaConfig.contactHaptics) {
            try {
                api.triggerHapticPulse(hand, 0.03F, 160F, (float) GorillaConfig.hapticStrength, 0F);
            } catch (Throwable ignored) {
            }
        }
        if (GorillaConfig.contactSound) {
            BlockState state = findContactBlock(level, pos);
            if (state != null) {
                SoundType type = state.getSoundType();
                level.playLocalSound(pos.x, pos.y, pos.z, type.getStepSound(), SoundSource.BLOCKS,
                        (float) GorillaConfig.contactVolume * type.getVolume(), type.getPitch(), false);
            }
        }
        return now;
    }

    private static BlockState findContactBlock(Level level, Vec3 p) {
        double e = GorillaConfig.handRadius + 0.03;
        double[][] offsets = {{0, -e, 0}, {e, 0, 0}, {-e, 0, 0}, {0, 0, e}, {0, 0, -e}, {0, e, 0}};
        for (double[] o : offsets) {
            BlockPos bp = BlockPos.containing(p.x + o[0], p.y + o[1], p.z + o[2]);
            BlockState state = level.getBlockState(bp);
            if (!state.getCollisionShape(level, bp).isEmpty()) {
                return state;
            }
        }
        return null;
    }

    private static int argb(int rgb) {
        return 0xFF000000 | (rgb & 0xFFFFFF);
    }

    public void renderDebugBoxes() {
        if (!dbgValid || !GorillaConfig.debug || !GorillaConfig.debugBoxes) return;

        long key = frameCounter * 16L + ClientDataHolderVR.getInstance().currentPass.ordinal();
        if (key == lastDrawKey) return;
        lastDrawKey = key;

        if (cachedPoseFrame != frameCounter) {
            cachedPoseFrame = frameCounter;
            cLeft = dbgLeft;
            cRight = dbgRight;
            cHead = dbgHead;
            try {
                VRPose renderPose = VRClientAPI.instance().getWorldRenderPose();
                if (renderPose != null) {
                    cHead = renderPose.getHead().getPos();
                    cLeft = renderHand(renderPose, true, cHead);
                    cRight = renderHand(renderPose, false, cHead);
                }
            } catch (Throwable ignored) {
            }
        }
        Vec3 left = cLeft;
        Vec3 right = cRight;
        Vec3 head = cHead;

        try {
            if (GorillaConfig.debugLeft) {
                drawCollider(left, GorillaConfig.handRadius, argb(dbgLeftHit ? GorillaConfig.colorHit : GorillaConfig.colorLeft));
            }
            if (GorillaConfig.debugRight) {
                drawCollider(right, GorillaConfig.handRadius, argb(dbgRightHit ? GorillaConfig.colorHit : GorillaConfig.colorRight));
            }
            if (GorillaConfig.debugHead) {
                drawCollider(head, GorillaConfig.headRadius, argb(GorillaConfig.colorHead));
            }
            if (GorillaConfig.debugBody && dbgBody != null) {
                Gizmos.cuboid(dbgBody, GizmoStyle.stroke(argb(GorillaConfig.colorBody)));
            }
        } catch (IllegalStateException ignored) {
        }
    }

    private static Vec3 renderHand(VRPose pose, boolean left, Vec3 head) {
        InteractionHand hand = (left == pose.isLeftHanded()) ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND;
        Vec3 p = pose.getHand(hand).getPos();
        Vec3 fromHead = p.subtract(head);
        double max = GorillaConfig.maxArmLength;
        if (fromHead.length() < max) return p;
        return head.add(fromHead.normalize().scale(max));
    }

    private static void drawCollider(Vec3 center, double r, int color) {
        if (GorillaConfig.colliderShape == GorillaConfig.Shape.CUBE) {
            Gizmos.cuboid(boxAt(center, r), GizmoStyle.stroke(color));
        } else {
            DebugRenderHelper.renderSphere(center, (float) r, color);
        }
    }

    private static boolean sendCrawl(boolean crawling) {
        try {
            if (ClientNetworking.SERVER_ALLOWS_CRAWLING) {
                ClientNetworking.sendServerPacket(new CrawlPayloadC2S(crawling));
                return true;
            }
        } catch (Throwable ignored) {
        }
        return false;
    }

    private String crawlStatusKey() {
        if (crawlSent) return "gorillavive.debug.crawl_ok";
        try {
            return ClientNetworking.SERVER_ALLOWS_CRAWLING ? "gorillavive.debug.crawl_wait" : "gorillavive.debug.crawl_no";
        } catch (Throwable t) {
            return "gorillavive.debug.crawl_no";
        }
    }

    private static boolean mobNear(ClientLevel level, LocalPlayer player, Vec3 handPos) {
        AABB area = new AABB(handPos, handPos).inflate(1.0);
        return !level.getEntities(player, area, e -> e instanceof LivingEntity && e.isAlive() && e.isAttackable()).isEmpty();
    }

    private static void showDebug(Component text) {
        try {
            Object gui = Minecraft.getInstance().gui;
            gui.getClass().getMethod("setOverlayMessage", Component.class, boolean.class).invoke(gui, text, false);
        } catch (Throwable ignored) {
        }
    }

    private void integrate(LocalPlayer player, ClientLevel level, VRPlayer vr, double dt) {
        velocity = velocity.add(0, -GorillaConfig.gravity * dt, 0);
        if (GorillaConfig.airDrag > 0) {
            velocity = velocity.scale(Math.max(0, 1 - GorillaConfig.airDrag * dt));
        }
        Vec3 step = velocity.scale(dt);
        Vec3 actual = applyMove(player, level, vr, step, true);
        pendingFlightMove = actual;

        double eps = 1.0E-6;
        double vx = velocity.x, vy = velocity.y, vz = velocity.z;
        boolean landed = step.y < 0 && actual.y > step.y + eps;
        if (Math.abs(actual.y - step.y) > eps) vy = 0;
        if (Math.abs(actual.x - step.x) > eps) vx = 0;
        if (Math.abs(actual.z - step.z) > eps) vz = 0;
        if (landed) {
            double f = Math.pow(GorillaConfig.groundFriction, dt * 20.0);
            vx *= f;
            vz *= f;
        }
        player.setOnGround(landed);
        velocity = new Vec3(vx, vy, vz);
    }

    private Vec3 applyMove(LocalPlayer player, ClientLevel level, VRPlayer vr, Vec3 move, boolean bodyBlocks) {
        AABB box = collisionBox(player);
        Clip c = clipMove(level, box, move);
        Vec3 d;
        if (!bodyBlocks) {
            d = move;
        } else if (c.overlap()) {
            d = isFree(level, box.move(move)) ? move : Vec3.ZERO;
        } else {
            d = c.moved();
        }
        if (d.lengthSqr() < 1.0E-14) return Vec3.ZERO;
        shiftPlayer(player, vr, d);
        return d;
    }

    private AABB collisionBox(LocalPlayer player) {
        AABB base = crawlSent
                ? player.getBoundingBox()
                : player.getDimensions(Pose.STANDING).makeBoundingBox(player.position());
        return base.inflate(0.002, 0.0, 0.002);
    }

    private static void shiftPlayer(LocalPlayer player, VRPlayer vr, Vec3 d) {
        player.setPosRaw(player.getX() + d.x, player.getY() + d.y, player.getZ() + d.z);
        player.setBoundingBox(player.getBoundingBox().move(d));
        moveOrigin(vr, d.x, d.y, d.z);
    }

    private static boolean isFree(Level level, AABB box) {
        return !level.getBlockCollisions(null, box).iterator().hasNext();
    }

    private void unstick(LocalPlayer player, ClientLevel level, VRPlayer vr) {
        if (GorillaConfig.bodyClip == GorillaConfig.BodyClip.HEAD_ONLY && (wasLeftTouching || wasRightTouching)) return;
        AABB box = collisionBox(player);
        if (isFree(level, box)) return;

        double[][] dirs = {{0, 1, 0}, {1, 0, 0}, {-1, 0, 0}, {0, 0, 1}, {0, 0, -1}};
        for (double d = 0.05; d <= 2.5; d += 0.05) {
            for (double[] dir : dirs) {
                if (dir[1] == 0 && d > 1.0) continue;
                Vec3 push = new Vec3(dir[0] * d, dir[1] * d, dir[2] * d);
                if (isFree(level, box.move(push))) {
                    shiftPlayer(player, vr, push);
                    velocity = Vec3.ZERO;
                    return;
                }
            }
        }
    }

    private static Vec3 rotateAround(Vec3 p, Vec3 pivot, float a) {
        double cos = Math.cos(a), sin = Math.sin(a);
        double dx = p.x - pivot.x, dz = p.z - pivot.z;
        return new Vec3(pivot.x + cos * dx + sin * dz, p.y, pivot.z - sin * dx + cos * dz);
    }

    private void rotateVelocities(float a) {
        averageVelocity = rotateAround(averageVelocity, Vec3.ZERO, a);
        ArrayDeque<Vec3> rotated = new ArrayDeque<>();
        Vec3 sum = Vec3.ZERO;
        for (Vec3 m : histMoves) {
            Vec3 r = rotateAround(m, Vec3.ZERO, a);
            rotated.addLast(r);
            sum = sum.add(r);
        }
        histMoves.clear();
        histMoves.addAll(rotated);
        histSum = sum;
    }

    private static void moveOrigin(VRPlayer vr, double dx, double dy, double dz) {
        Vec3 o = vr.roomOrigin;
        vr.setRoomOrigin(o.x + dx, o.y + dy, o.z + dz, false);
    }

    private static void syncRenderOrigins(VRPlayer vr, Vec3 headPivot) {
        VRData pre = vr.vrdata_world_pre;
        VRData post = vr.vrdata_world_post;
        Vec3 origin = vr.roomOrigin;
        if (post != null) {
            post.origin = origin;
        }
        if (pre != null) {
            float delta = (post != null ? post.rotation_radians : pre.rotation_radians) - pre.rotation_radians;
            while (delta > Math.PI) delta -= (float) (2 * Math.PI);
            while (delta < -Math.PI) delta += (float) (2 * Math.PI);
            pre.origin = delta == 0.0F ? origin : rotateAround(origin, headPivot, -delta);
        }
    }

    private void applyHeightLock() {
        VRSettings settings = ClientDataHolderVR.getInstance().vrSettings;
        if (savedRealisticJump == null) {
            savedRealisticJump = settings.realisticJumpEnabled;
        }
        if (savedRealisticSneak == null) {
            savedRealisticSneak = settings.realisticSneakEnabled;
        }
        settings.realisticJumpEnabled = VRSettings.RealisticJump.OFF;
        settings.realisticSneakEnabled = false;
    }

    private void restoreHeightLock() {
        try {
            VRSettings settings = ClientDataHolderVR.getInstance().vrSettings;
            if (savedRealisticJump != null) {
                settings.realisticJumpEnabled = savedRealisticJump;
            }
            if (savedRealisticSneak != null) {
                settings.realisticSneakEnabled = savedRealisticSneak;
            }
        } catch (Throwable ignored) {
        }
        savedRealisticJump = null;
        savedRealisticSneak = null;
    }

    private static double computeRoomDrop(VRClientAPI api, VRPose room) {
        double drop = -1.2;
        try {
            double physicalHead = room.getHead().getPos().y * api.getWorldScale();
            if (physicalHead > 0.5) {
                drop = -(physicalHead - GorillaConfig.headHeightAboveFeet);
            }
        } catch (Throwable ignored) {
        }
        return Math.max(-2.5, Math.min(0.0, drop));
    }

    private void syncRoomOriginY(LocalPlayer player, VRPlayer vr, double headRoomY, double dt) {
        double h = GorillaConfig.headHeightAboveFeet;
        boolean glitch = !Double.isNaN(lastHeadRoomY) && Math.abs(headRoomY - lastHeadRoomY) > 0.8;
        lastHeadRoomY = headRoomY;
        if (Double.isNaN(headBase) || glitch || GorillaConfig.lockBodyHeight) {
            headBase = headRoomY;
        } else {
            double k = 1.0 - Math.exp(-dt / 1.5);
            headBase += (headRoomY - headBase) * k;
        }
        roomDrop = Math.max(-4.0, Math.min(1.0, h - headBase));
        double targetY = player.getY() + roomDrop;
        double diff = targetY - vr.roomOrigin.y;
        if (Math.abs(diff) > 1.0E-6) {
            moveOrigin(vr, 0, diff, 0);
        }
    }

    private void storeVelocity(Vec3 move, double dt) {
        histMoves.addLast(move);
        histDts.addLast(dt);
        histSum = histSum.add(move);
        histTime += dt;

        while (histMoves.size() > 1 && histTime - histDts.peekFirst() >= GorillaConfig.velocityWindow) {
            histSum = histSum.subtract(histMoves.removeFirst());
            histTime -= histDts.removeFirst();
        }
        averageVelocity = histTime > 1.0E-6 ? histSum.scale(1.0 / histTime) : Vec3.ZERO;
    }

    private static VRData frameData(VRPlayer vr) {
        return vr.vrdata_world_post != null ? vr.vrdata_world_post : vr.vrdata_world_pre;
    }

    private static float liveRotation() {
        float r = Float.isNaN(smoothRot) ? ClientDataHolderVR.getInstance().vrSettings.worldRotation : smoothRot;
        return Mth.DEG_TO_RAD * r;
    }

    private static Vec3 toWorld(VRPlayer vr, Vec3 roomPos) {
        return toWorld(vr, roomPos, liveRotation());
    }

    private static Vec3 toWorld(VRPlayer vr, Vec3 roomPos, float rotation) {
        VRData d = frameData(vr);
        Vector3f v = new Vector3f((float) roomPos.x, (float) roomPos.y, (float) roomPos.z)
                .mul(d.worldScale)
                .rotateY(rotation);
        Vec3 o = vr.roomOrigin;
        return new Vec3(o.x + v.x, o.y + v.y, o.z + v.z);
    }

    private Vec3 handPosition(VRPlayer vr, VRPose room, boolean left, Vec3 head) {
        InteractionHand hand = (left == room.isLeftHanded()) ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND;
        VRBodyPartData d = room.getHand(hand);
        Vec3 p = toWorld(vr, d.getPos());
        Vec3 fromHead = p.subtract(head);
        double max = GorillaConfig.maxArmLength;
        if (fromHead.length() < max) return p;
        return head.add(fromHead.normalize().scale(max));
    }

    private record Sweep(Vec3 end, boolean hit, boolean startOverlap) {}

    private record Clip(Vec3 moved, boolean hit, boolean overlap) {}

    private static AABB boxAt(Vec3 c, double r) {
        return new AABB(c.x - r, c.y - r, c.z - r, c.x + r, c.y + r, c.z + r);
    }

    private static Sweep sweep(Level level, Vec3 start, double r, Vec3 move, double slide) {
        if (GorillaConfig.colliderShape == GorillaConfig.Shape.CUBE) {
            return sweepBox(level, start, r, move);
        }
        return sweepSphere(level, start, r, move, slide);
    }

    private static final double SINGLE_HAND_SLIDE = 0.001;

    private static Sweep sweepBox(Level level, Vec3 start, double r, Vec3 move) {
        Clip c = clipMove(level, boxAt(start, r), move);
        return new Sweep(start.add(c.moved()), c.hit(), c.overlap());
    }

    private static boolean gripNear(Level level, Vec3 center, double r) {
        double grip = GorillaConfig.gripDistance;
        if (grip <= 0.0) return false;
        double reach = r + grip;
        List<AABB> boxes = new ArrayList<>();
        for (VoxelShape shape : level.getBlockCollisions(null, new AABB(center, center).inflate(reach + 0.01))) {
            boxes.addAll(shape.toAabbs());
        }
        return !boxes.isEmpty() && minDistance(boxes, center) < reach;
    }

    private static Sweep sweepSphere(Level level, Vec3 start, double r, Vec3 move, double slide) {
        AABB region = new AABB(start, start.add(move)).inflate(r + 0.01);
        List<AABB> boxes = new ArrayList<>();
        for (VoxelShape shape : level.getBlockCollisions(null, region)) {
            boxes.addAll(shape.toAabbs());
        }
        if (boxes.isEmpty()) {
            return new Sweep(start.add(move), false, false);
        }
        if (minDistance(boxes, start) < r - 1.0E-4) {
            return new Sweep(start, true, true);
        }

        int steps = (int) Math.max(1, Math.min(64, Math.ceil(move.length() / (r * 0.5))));
        double tFree = 0.0;
        double tHit = -1.0;
        for (int i = 1; i <= steps; i++) {
            double t = (double) i / steps;
            if (isPenetrating(boxes, start.add(move.scale(t)), r)) {
                tHit = t;
                break;
            }
            tFree = t;
        }

        if (tHit < 0) {
            double moveLen = move.length();
            if (moveLen > 1.0E-9) {
                double small = r * 0.995 * 0.66;
                double reach = moveLen + r * 0.995 * 0.34;
                Vec3 dir = move.scale(1.0 / moveLen);
                int n = (int) Math.max(1, Math.min(64, Math.ceil(reach / (small * 0.5))));
                for (int i = 0; i <= n; i++) {
                    if (isPenetrating(boxes, start.add(dir.scale(reach * i / n)), small)) {
                        return new Sweep(start, true, false);
                    }
                }
            }
            return new Sweep(start.add(move), false, false);
        }

        double lo = tFree;
        double hi = tHit;
        for (int k = 0; k < 10; k++) {
            double mid = (lo + hi) * 0.5;
            if (isPenetrating(boxes, start.add(move.scale(mid)), r)) {
                hi = mid;
            } else {
                lo = mid;
            }
        }
        Vec3 contact = start.add(move.scale(lo));
        Vec3 normal = contactNormal(boxes, contact, move);
        Vec3 rest = move.scale(1.0 - lo);

        Vec3 along = rest.subtract(normal.scale(rest.dot(normal))).scale(slide);
        Vec3 end = contact.add(along);
        if (isPenetrating(boxes, end, r)) {
            end = contact;
        }
        return new Sweep(end, true, false);
    }

    private static double distanceToBox(AABB b, Vec3 p) {
        double dx = Math.max(Math.max(b.minX - p.x, 0.0), p.x - b.maxX);
        double dy = Math.max(Math.max(b.minY - p.y, 0.0), p.y - b.maxY);
        double dz = Math.max(Math.max(b.minZ - p.z, 0.0), p.z - b.maxZ);
        return Math.sqrt(dx * dx + dy * dy + dz * dz);
    }

    private static double minDistance(List<AABB> boxes, Vec3 p) {
        double best = Double.MAX_VALUE;
        for (AABB b : boxes) {
            best = Math.min(best, distanceToBox(b, p));
        }
        return best;
    }

    private static boolean isPenetrating(List<AABB> boxes, Vec3 center, double r) {
        double limit = r - 1.0E-6;
        for (AABB b : boxes) {
            if (distanceToBox(b, center) < limit) return true;
        }
        return false;
    }

    private static Vec3 contactNormal(List<AABB> boxes, Vec3 center, Vec3 movement) {
        AABB nearest = null;
        double best = Double.MAX_VALUE;
        for (AABB b : boxes) {
            double d = distanceToBox(b, center);
            if (d < best) {
                best = d;
                nearest = b;
            }
        }
        if (nearest != null && best > 1.0E-9) {
            Vec3 closest = new Vec3(
                    Math.max(nearest.minX, Math.min(center.x, nearest.maxX)),
                    Math.max(nearest.minY, Math.min(center.y, nearest.maxY)),
                    Math.max(nearest.minZ, Math.min(center.z, nearest.maxZ)));
            return center.subtract(closest).normalize();
        }

        return movement.lengthSqr() > 0 ? movement.normalize().scale(-1.0) : new Vec3(0, 1, 0);
    }

    private static Clip clipMove(Level level, AABB box, Vec3 move) {
        if (level.getBlockCollisions(null, box.deflate(1.0E-4)).iterator().hasNext()) {
            return new Clip(Vec3.ZERO, true, true);
        }
        List<VoxelShape> shapes = new ArrayList<>();
        for (VoxelShape s : level.getBlockCollisions(null, box.expandTowards(move))) {
            shapes.add(s);
        }

        double dx = move.x, dy = move.y, dz = move.z;
        double ax = dx, ay = dy, az = dz;
        AABB b = box;

        ay = clip(Direction.Axis.Y, b, shapes, ay);
        b = b.move(0, ay, 0);
        if (Math.abs(dx) >= Math.abs(dz)) {
            ax = clip(Direction.Axis.X, b, shapes, ax);
            b = b.move(ax, 0, 0);
            az = clip(Direction.Axis.Z, b, shapes, az);
        } else {
            az = clip(Direction.Axis.Z, b, shapes, az);
            b = b.move(0, 0, az);
            ax = clip(Direction.Axis.X, b, shapes, ax);
        }

        boolean hit = Math.abs(ax - dx) > 1.0E-9 || Math.abs(ay - dy) > 1.0E-9 || Math.abs(az - dz) > 1.0E-9;
        return new Clip(new Vec3(ax, ay, az), hit, false);
    }

    private static double clip(Direction.Axis axis, AABB box, List<VoxelShape> shapes, double d) {
        if (d == 0.0) return 0.0;
        for (VoxelShape shape : shapes) {
            d = shape.collide(axis, box, d);
        }
        return d;
    }
}
