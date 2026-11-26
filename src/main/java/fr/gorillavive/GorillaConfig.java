package fr.gorillavive;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

public final class GorillaConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("gorillavive.json");

    public static boolean enabled = true;

    public enum SwingMode {
        NEVER,
        EMPTY_HAND,
        TOUCHING
    }

    public static SwingMode swingMode = SwingMode.NEVER;

    public enum Shape {
        SPHERE,
        CUBE
    }

    public static Shape colliderShape = Shape.SPHERE;

    public enum BodyClip {
        FULL,
        HEAD_ONLY
    }

    public static BodyClip bodyClip = BodyClip.FULL;

    public static boolean handMining = false;

    public static boolean creativeSwing = true;

    public static boolean ghostHands = true;

    public static boolean lockBodyHeight = true;

    public static boolean turnAroundHand = true;

    public static double velocityWindow = 0.08;
    public static double maxArmLength = 1.5;
    public static double unStickDistance = 1.0;
    public static double gripDistance = 0.0;
    public static double velocityLimit = 0.8;
    public static double maxJumpSpeed = 6.5;
    public static double jumpMultiplier = 1.1;
    public static double handRadius = 0.05;
    public static double headRadius = 0.15;
    public static double headHeightAboveFeet = 0.5;
    public static boolean contactSound = true;
    public static boolean contactHaptics = true;
    public static double contactVolume = 0.5;
    public static double hapticStrength = 0.6;
    public static boolean debugLeft = true;
    public static boolean debugRight = true;
    public static boolean debugHead = true;
    public static boolean debugBody = false;
    public static boolean debugBoxes = true;

    public static int colorLeft = 0xFF0000;
    public static int colorRight = 0xFF0000;
    public static int colorHit = 0x00FF40;
    public static int colorHead = 0x3FA9FF;
    public static int colorBody = 0xFFFFFF;
    public static boolean debug = false;
    public static double handForwardOffset = 0.0;

    public static double gravity = 9.8;
    public static double slideFactor = 0.03;
    public static double airDrag = 0.0;
    public static double groundFriction = 0.6;

    private GorillaConfig() {}

    private static String hex(int rgb) {
        return String.format("#%06X", rgb & 0xFFFFFF);
    }

    private static int parseHex(String text, int fallback) {
        if (text == null) return fallback;
        try {
            String t = text.trim();
            if (t.startsWith("#")) t = t.substring(1);
            return Integer.parseInt(t, 16) & 0xFFFFFF;
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    public static void load() {
        try {
            if (Files.exists(FILE)) {
                Loaded l = GSON.fromJson(Files.readString(FILE), Loaded.class);
                if (l != null) l.apply();
            }
            save();
        } catch (Exception e) {
            System.err.println("[GorillaVive] could not read the config, using defaults: " + e);
        }
        velocityWindow = Math.max(0.02, velocityWindow);
    }

    public static void save() throws IOException {
        Files.writeString(FILE, GSON.toJson(new Loaded()));
    }

    private static final class Loaded {
        boolean enabled = GorillaConfig.enabled;
        SwingMode swingMode = GorillaConfig.swingMode;
        Shape colliderShape = GorillaConfig.colliderShape;
        BodyClip bodyClip = GorillaConfig.bodyClip;
        boolean handMining = GorillaConfig.handMining;
        boolean creativeSwing = GorillaConfig.creativeSwing;
        boolean ghostHands = GorillaConfig.ghostHands;
        boolean lockBodyHeight = GorillaConfig.lockBodyHeight;
        boolean turnAroundHand = GorillaConfig.turnAroundHand;
        double velocityWindow = GorillaConfig.velocityWindow;
        double maxArmLength = GorillaConfig.maxArmLength;
        double unStickDistance = GorillaConfig.unStickDistance;
        double gripDistance = GorillaConfig.gripDistance;
        double velocityLimit = GorillaConfig.velocityLimit;
        double maxJumpSpeed = GorillaConfig.maxJumpSpeed;
        double jumpMultiplier = GorillaConfig.jumpMultiplier;
        double handRadius = GorillaConfig.handRadius;
        double headRadius = GorillaConfig.headRadius;
        double headHeightAboveFeet = GorillaConfig.headHeightAboveFeet;
        boolean contactSound = GorillaConfig.contactSound;
        boolean contactHaptics = GorillaConfig.contactHaptics;
        double contactVolume = GorillaConfig.contactVolume;
        double hapticStrength = GorillaConfig.hapticStrength;
        boolean debugLeft = GorillaConfig.debugLeft;
        boolean debugRight = GorillaConfig.debugRight;
        boolean debugHead = GorillaConfig.debugHead;
        boolean debugBody = GorillaConfig.debugBody;
        boolean debugBoxes = GorillaConfig.debugBoxes;
        String colorLeft = hex(GorillaConfig.colorLeft);
        String colorRight = hex(GorillaConfig.colorRight);
        String colorHit = hex(GorillaConfig.colorHit);
        String colorHead = hex(GorillaConfig.colorHead);
        String colorBody = hex(GorillaConfig.colorBody);
        boolean debug = GorillaConfig.debug;
        double handForwardOffset = GorillaConfig.handForwardOffset;
        double gravity = GorillaConfig.gravity;
        double airDrag = GorillaConfig.airDrag;
        double slideFactor = GorillaConfig.slideFactor;
        double groundFriction = GorillaConfig.groundFriction;

        void apply() {
            GorillaConfig.enabled = enabled;
            GorillaConfig.swingMode = swingMode == null ? SwingMode.NEVER : swingMode;
            GorillaConfig.colliderShape = colliderShape == null ? Shape.SPHERE : colliderShape;
            GorillaConfig.bodyClip = bodyClip == null ? BodyClip.FULL : bodyClip;
            GorillaConfig.handMining = handMining;
            GorillaConfig.creativeSwing = creativeSwing;
            GorillaConfig.ghostHands = ghostHands;
            GorillaConfig.lockBodyHeight = lockBodyHeight;
            GorillaConfig.turnAroundHand = turnAroundHand;
            GorillaConfig.velocityWindow = velocityWindow;
            GorillaConfig.maxArmLength = maxArmLength;
            GorillaConfig.unStickDistance = unStickDistance;
            GorillaConfig.gripDistance = gripDistance;
            GorillaConfig.velocityLimit = velocityLimit;
            GorillaConfig.maxJumpSpeed = maxJumpSpeed;
            GorillaConfig.jumpMultiplier = jumpMultiplier;
            GorillaConfig.handRadius = handRadius;
            GorillaConfig.headRadius = headRadius;
            GorillaConfig.headHeightAboveFeet = headHeightAboveFeet;
            GorillaConfig.contactSound = contactSound;
            GorillaConfig.contactHaptics = contactHaptics;
            GorillaConfig.contactVolume = contactVolume;
            GorillaConfig.hapticStrength = hapticStrength;
            GorillaConfig.debugLeft = debugLeft;
            GorillaConfig.debugRight = debugRight;
            GorillaConfig.debugHead = debugHead;
            GorillaConfig.debugBody = debugBody;
            GorillaConfig.debugBoxes = debugBoxes;
            GorillaConfig.colorLeft = parseHex(colorLeft, GorillaConfig.colorLeft);
            GorillaConfig.colorRight = parseHex(colorRight, GorillaConfig.colorRight);
            GorillaConfig.colorHit = parseHex(colorHit, GorillaConfig.colorHit);
            GorillaConfig.colorHead = parseHex(colorHead, GorillaConfig.colorHead);
            GorillaConfig.colorBody = parseHex(colorBody, GorillaConfig.colorBody);
            GorillaConfig.debug = debug;
            GorillaConfig.handForwardOffset = handForwardOffset;
            GorillaConfig.gravity = gravity;
            GorillaConfig.airDrag = airDrag;
            GorillaConfig.slideFactor = slideFactor;
            GorillaConfig.groundFriction = groundFriction;
        }
    }
}
