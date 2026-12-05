# GorillaVive

A **Vivecraft** addon for **Fabric / Minecraft 26.3** that replaces walking with **Gorilla Tag** locomotion.

Push on blocks with your hands to move, grab walls and ceilings, and launch yourself when you let go.

Based on [Another-Axiom/GorillaLocomotion](https://github.com/Another-Axiom/GorillaLocomotion) (MIT): `Player.cs` ported to Java.

Français : [README.fr.md](README.fr.md)

## Features

- **Gorilla Tag movement**: hand collisions are computed every frame (spheres by default, cubes optional), with the same minimal sliding on contact as the original.
- **Fixed view height**: your view stays at a fixed height above the ground. Crouching, tiptoeing or jumping in real life does nothing. Vivecraft's real-life jump and sneak are turned off while the mod is active.
- **Ghost hands**: hand models stop against blocks while your real controllers keep going. Display only.
- **Smooth stick turning**: snap and smooth turn are applied every frame. When a hand touches a block, you turn around that hand (both hands: the point between them). With no hand touching, you turn around yourself.
- **Hits and mining**: choose when Vivecraft's own swing and mining are switched off (never, empty hand on contact, on contact), so you can still hit mobs and break blocks with tools. Works in creative too.
- **Contact feedback**: footstep sound of the touched block and controller vibration, for each hand.
- **Low hitbox**: the player is in the crawling pose (0.6 hitbox) so the virtual floor is lowered like in Gorilla Tag. Your own model stays upright.
- **Debug tools**: status in the action bar and collision boxes drawn like the vanilla hitbox view (F3+B), with colors you can change.
- **In-game config** with English and French translations.

## Requirements

- Minecraft 26.3
- Fabric Loader 0.19.0 or newer, Java 25
- [Fabric API](https://modrinth.com/mod/fabric-api)
- [Vivecraft](https://modrinth.com/mod/vivecraft) (developed against `26.3-1.3.17-fabric`)
- Optional, for the config screen: [YetAnotherConfigLib](https://modrinth.com/mod/yacl) and [Mod Menu](https://modrinth.com/mod/modmenu)

## Install

Put the jar in `mods/` next to Fabric API and Vivecraft, in the same Fabric 26.3 profile. Start the game in VR.

## Build

Requirements: JDK 25.

```
gradle wrapper
./gradlew build
```

The jar is in `build/libs/`.

## Config

In game: Mod Menu -> GorillaVive. The screen has four categories:

| Category | What it holds |
| --- | --- |
| General | Mod on/off, fixed view height, ghost hands, hits and mining, contact sound and vibration |
| Movement | Turning, launch, physics (gravity, friction, air drag), reach, grip and sliding |
| Body | Head height, hand and head sizes, collider shape, what blocks your pulls |
| Debug | Status display, collision boxes, colors |

The file is `config/gorillavive.json`, created on first launch.

## Multiplayer

The mod is optional on both sides, like Vivecraft. If the server has it too, players who also have the mod see you standing instead of in the lying pose. Players without the mod see a normal player.

## Notes

- Only active in VR, not in seated mode, and not in water, lava, on ladders, with an elytra, in creative flight or when riding.
- On a vanilla survival server, hanging in the air for a long time can trigger the "floating too long" kick.
- Choosing "Head only" for what blocks your pulls grips better when climbing, but your body can end up inside blocks and a server may push you back.
- To add an icon, put your own `icon.png` in `src/main/resources/assets/gorillavive/`.

## Credits

- [Another-Axiom/GorillaLocomotion](https://github.com/Another-Axiom/GorillaLocomotion) for the original locomotion (MIT)
- [Vivecraft](https://github.com/Vivecraft/VivecraftMod) for the VR layer

## License

MIT.
