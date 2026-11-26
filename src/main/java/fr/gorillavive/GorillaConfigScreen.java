package fr.gorillavive;

import dev.isxander.yacl3.api.ConfigCategory;
import dev.isxander.yacl3.api.Option;
import dev.isxander.yacl3.api.OptionDescription;
import dev.isxander.yacl3.api.OptionGroup;
import dev.isxander.yacl3.api.YetAnotherConfigLib;
import dev.isxander.yacl3.api.controller.ColorControllerBuilder;
import dev.isxander.yacl3.api.controller.DoubleSliderControllerBuilder;
import dev.isxander.yacl3.api.controller.EnumControllerBuilder;
import dev.isxander.yacl3.api.controller.TickBoxControllerBuilder;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

import java.awt.Color;
import java.io.IOException;
import java.util.Locale;
import java.util.function.Consumer;
import java.util.function.Supplier;

public final class GorillaConfigScreen {
    private static final String P = "gorillavive.config.";

    private GorillaConfigScreen() {}

    public static Screen create(Screen parent) {
        OptionGroup core = group("core",
                bool("enabled", 2, true, () -> GorillaConfig.enabled, v -> GorillaConfig.enabled = v),
                bool("ghost_hands", 2, true, () -> GorillaConfig.ghostHands, v -> GorillaConfig.ghostHands = v));

        Option<GorillaConfig.SwingMode> swingMode = Option.<GorillaConfig.SwingMode>createBuilder()
                .name(Component.translatable(P + "swing_mode"))
                .description(description("swing_mode", 4))
                .binding(GorillaConfig.SwingMode.NEVER, () -> GorillaConfig.swingMode, v -> GorillaConfig.swingMode = v)
                .controller(o -> EnumControllerBuilder.create(o)
                        .enumClass(GorillaConfig.SwingMode.class)
                        .formatValue(v -> Component.translatable(
                                P + "swing_mode.value." + v.name().toLowerCase(Locale.ROOT))))
                .build();

        OptionGroup hits = group("hits",
                bool("hand_mining", 2, false, () -> GorillaConfig.handMining, v -> GorillaConfig.handMining = v),
                bool("creative_swing", 2, true, () -> GorillaConfig.creativeSwing, v -> GorillaConfig.creativeSwing = v),
                swingMode);

        OptionGroup feedback = group("feedback",
                bool("contact_sound", 2, true, () -> GorillaConfig.contactSound, v -> GorillaConfig.contactSound = v),
                dbl("contact_volume", 2, 0.5, () -> GorillaConfig.contactVolume, v -> GorillaConfig.contactVolume = v, 0.0, 1.5, 0.05),
                bool("contact_haptics", 2, true, () -> GorillaConfig.contactHaptics, v -> GorillaConfig.contactHaptics = v),
                dbl("haptic_strength", 2, 0.6, () -> GorillaConfig.hapticStrength, v -> GorillaConfig.hapticStrength = v, 0.0, 1.0, 0.05));

        ConfigCategory general = ConfigCategory.createBuilder()
                .name(Component.translatable(P + "category.general"))
                .group(core).group(hits).group(feedback)
                .build();

        OptionGroup turning = group("turning",
                bool("turn_around_hand", 2, true, () -> GorillaConfig.turnAroundHand, v -> GorillaConfig.turnAroundHand = v));

        OptionGroup launch = group("launch",
                dbl("velocity_limit", 2, 0.8, () -> GorillaConfig.velocityLimit, v -> GorillaConfig.velocityLimit = v, 0.0, 3.0, 0.05),
                dbl("max_jump_speed", 2, 6.5, () -> GorillaConfig.maxJumpSpeed, v -> GorillaConfig.maxJumpSpeed = v, 1.0, 20.0, 0.5),
                dbl("jump_multiplier", 2, 1.1, () -> GorillaConfig.jumpMultiplier, v -> GorillaConfig.jumpMultiplier = v, 0.5, 3.0, 0.05),
                dbl("velocity_window", 2, 0.08, () -> GorillaConfig.velocityWindow, v -> GorillaConfig.velocityWindow = v, 0.02, 0.3, 0.01));

        Option<GorillaConfig.BodyClip> bodyClip = Option.<GorillaConfig.BodyClip>createBuilder()
                .name(Component.translatable(P + "body_clip"))
                .description(description("body_clip", 3))
                .binding(GorillaConfig.BodyClip.FULL, () -> GorillaConfig.bodyClip, v -> GorillaConfig.bodyClip = v)
                .controller(o -> EnumControllerBuilder.create(o)
                        .enumClass(GorillaConfig.BodyClip.class)
                        .formatValue(v -> Component.translatable(
                                P + "body_clip.value." + v.name().toLowerCase(Locale.ROOT))))
                .build();

        OptionGroup physics = group("physics",
                bodyClip,
                dbl("gravity", 2, 9.8, () -> GorillaConfig.gravity, v -> GorillaConfig.gravity = v, 1.0, 40.0, 0.5),
                dbl("slide_factor", 2, 0.03, () -> GorillaConfig.slideFactor, v -> GorillaConfig.slideFactor = v, 0.0, 1.0, 0.01),
                dbl("ground_friction", 2, 0.6, () -> GorillaConfig.groundFriction, v -> GorillaConfig.groundFriction = v, 0.1, 1.0, 0.05),
                dbl("air_drag", 2, 0.0, () -> GorillaConfig.airDrag, v -> GorillaConfig.airDrag = v, 0.0, 3.0, 0.05));

        OptionGroup reach = group("reach",
                dbl("max_arm_length", 2, 1.5, () -> GorillaConfig.maxArmLength, v -> GorillaConfig.maxArmLength = v, 0.5, 3.0, 0.05),
                dbl("grip_distance", 3, 0.0, () -> GorillaConfig.gripDistance, v -> GorillaConfig.gripDistance = v, 0.0, 0.2, 0.005),
                dbl("unstick_distance", 2, 1.0, () -> GorillaConfig.unStickDistance, v -> GorillaConfig.unStickDistance = v, 0.2, 3.0, 0.05));

        ConfigCategory movement = ConfigCategory.createBuilder()
                .name(Component.translatable(P + "category.movement"))
                .group(turning).group(launch).group(physics).group(reach)
                .build();

        OptionGroup debugDisplay = group("debug_display",
                bool("debug", 2, false, () -> GorillaConfig.debug, v -> GorillaConfig.debug = v));

        OptionGroup debugShapes = group("debug_shapes",
                bool("debug_boxes", 2, true, () -> GorillaConfig.debugBoxes, v -> GorillaConfig.debugBoxes = v),
                bool("debug_left", 2, true, () -> GorillaConfig.debugLeft, v -> GorillaConfig.debugLeft = v),
                bool("debug_right", 2, true, () -> GorillaConfig.debugRight, v -> GorillaConfig.debugRight = v),
                bool("debug_head", 2, true, () -> GorillaConfig.debugHead, v -> GorillaConfig.debugHead = v),
                bool("debug_body", 2, false, () -> GorillaConfig.debugBody, v -> GorillaConfig.debugBody = v));

        OptionGroup debugColors = group("debug_colors",
                color("color_left", 0xFF0000, () -> GorillaConfig.colorLeft, v -> GorillaConfig.colorLeft = v),
                color("color_right", 0xFF0000, () -> GorillaConfig.colorRight, v -> GorillaConfig.colorRight = v),
                color("color_hit", 0x00FF40, () -> GorillaConfig.colorHit, v -> GorillaConfig.colorHit = v),
                color("color_head", 0x3FA9FF, () -> GorillaConfig.colorHead, v -> GorillaConfig.colorHead = v),
                color("color_body", 0xFFFFFF, () -> GorillaConfig.colorBody, v -> GorillaConfig.colorBody = v));

        ConfigCategory debug = ConfigCategory.createBuilder()
                .name(Component.translatable(P + "category.debug"))
                .group(debugDisplay).group(debugShapes).group(debugColors)
                .build();

        Option<GorillaConfig.Shape> shape = Option.<GorillaConfig.Shape>createBuilder()
                .name(Component.translatable(P + "collider_shape"))
                .description(description("collider_shape", 3))
                .binding(GorillaConfig.Shape.SPHERE, () -> GorillaConfig.colliderShape, v -> GorillaConfig.colliderShape = v)
                .controller(o -> EnumControllerBuilder.create(o)
                        .enumClass(GorillaConfig.Shape.class)
                        .formatValue(v -> Component.translatable(
                                P + "collider_shape.value." + v.name().toLowerCase(Locale.ROOT))))
                .build();

        OptionGroup size = group("size",
                shape,
                dbl("head_height", 2, 0.5, () -> GorillaConfig.headHeightAboveFeet, v -> GorillaConfig.headHeightAboveFeet = v, 0.2, 1.2, 0.05),
                bool("lock_body_height", 3, true, () -> GorillaConfig.lockBodyHeight, v -> GorillaConfig.lockBodyHeight = v),
                dbl("hand_radius", 2, 0.05, () -> GorillaConfig.handRadius, v -> GorillaConfig.handRadius = v, 0.02, 0.2, 0.01),
                dbl("head_radius", 2, 0.15, () -> GorillaConfig.headRadius, v -> GorillaConfig.headRadius = v, 0.05, 0.4, 0.01));

        ConfigCategory body = ConfigCategory.createBuilder()
                .name(Component.translatable(P + "category.body"))
                .group(size)
                .build();

        return YetAnotherConfigLib.createBuilder()
                .title(Component.translatable(P + "title"))
                .category(general)
                .category(movement)
                .category(body)
                .category(debug)
                .save(() -> {
                    try {
                        GorillaConfig.save();
                    } catch (IOException e) {
                        System.err.println("[GorillaVive] could not save the config: " + e);
                    }
                })
                .build()
                .generateScreen(parent);
    }

    private static OptionGroup group(String id, Option<?>... options) {
        OptionGroup.Builder b = OptionGroup.createBuilder()
                .name(Component.translatable(P + "group." + id));
        for (Option<?> o : options) {
            b.option(o);
        }
        return b.build();
    }

    private static OptionDescription description(String id, int paragraphs) {
        MutableComponent text = Component.translatable(P + id + ".desc");
        for (int i = 2; i <= paragraphs; i++) {
            text.append(Component.literal("\n\n")).append(Component.translatable(P + id + ".desc." + i));
        }
        return OptionDescription.of(text);
    }

    private static Option<Boolean> bool(String id, int paragraphs, boolean def,
                                        Supplier<Boolean> get, Consumer<Boolean> set) {
        return Option.<Boolean>createBuilder()
                .name(Component.translatable(P + id))
                .description(description(id, paragraphs))
                .binding(def, get, set)
                .controller(TickBoxControllerBuilder::create)
                .build();
    }

    private static Option<Color> color(String id, int def, Supplier<Integer> get, Consumer<Integer> set) {
        return Option.<Color>createBuilder()
                .name(Component.translatable(P + id))
                .description(description(id, 2))
                .binding(new Color(def), () -> new Color(get.get()), c -> set.accept(c.getRGB() & 0xFFFFFF))
                .controller(ColorControllerBuilder::create)
                .build();
    }

    private static Option<Double> dbl(String id, int paragraphs, double def,
                                      Supplier<Double> get, Consumer<Double> set,
                                      double min, double max, double step) {
        return Option.<Double>createBuilder()
                .name(Component.translatable(P + id))
                .description(description(id, paragraphs))
                .binding(def, get, set)
                .controller(o -> DoubleSliderControllerBuilder.create(o).range(min, max).step(step))
                .build();
    }
}
