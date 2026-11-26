# GorillaVive

**Vivecraft** addon for **Fabric / Minecraft 26.3**: replaces walking with **Gorilla Tag** locomotion.
Push on blocks with your hands to move, grab walls and ceilings, and launch yourself when you let go.

Based on [Another-Axiom/GorillaLocomotion](https://github.com/Another-Axiom/GorillaLocomotion) (MIT) - `Player.cs` ported to Java.

Français : [README.fr.md](README.fr.md)

## Build
Requirements: JDK 25.
```
gradle wrapper        # or copy the gradle/ folder + gradlew from fabric-example-mod
./gradlew build       # jar in build/libs/
```
Put the jar in `mods/` with **Fabric API** and **Vivecraft** (same Fabric 26.3 profile).

## Config
In-game config: Mod Menu -> GorillaVive (needs YetAnotherConfigLib + Mod Menu). The screen follows Minecraft's language (English and French included).
`config/gorillavive.json` (created on first launch): `enabled`, `maxArmLength`, `velocityLimit`,
`maxJumpSpeed`, `jumpMultiplier`, `velocityWindow` (seconds), `gravity`, `groundFriction`, etc.

## Multiplayer
The mod is optional on both sides, like Vivecraft. If the server has it too, players who also have the mod see you
standing (no lying pose) while you use Gorilla locomotion. Players without the mod see you as a normal player.

## Notes
- Only active in VR, not in seated mode, and not in water/lava/on ladders/with elytra/in creative flight/when riding.
- Stick turning is applied every frame, and pivots around a hand touching a block (both hands: the point between them). With no hand touching, it is centered on you as usual. Can be turned off in the config.
- Fixed view height (on by default): your view stays at a fixed height above the ground, so crouching, tiptoeing or jumping in real life does nothing, and Vivecraft's real-life jump and sneak are off while the mod is active.
- Ghost hands (on by default): your hand models stop against blocks while your real controllers keep going, like in Gorilla Tag. Display only, can be turned off in the config.
- While the mod is active your character is in the crawling pose (0.6 hitbox) so the virtual floor is lowered like in Gorilla Tag; your own model is displayed upright (no visible legs).
- On a vanilla survival server, hanging in the air for a long time can trigger the "floating too long" kick.
- Icon: put your own `icon.png` in `src/main/resources/assets/gorillavive/`.
