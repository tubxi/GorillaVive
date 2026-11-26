# GorillaVive

Addon **Vivecraft** pour **Fabric / Minecraft 26.3** : remplace la locomotion par celle de **Gorilla Tag**.
On pousse sur les blocs avec les mains pour se propulser, on s'accroche aux murs et aux plafonds, on se lance en lâchant.

Basé sur [Another-Axiom/GorillaLocomotion](https://github.com/Another-Axiom/GorillaLocomotion) (MIT) - `Player.cs` porté en Java.

English: [README.md](README.md)

## Compiler
Prérequis : JDK 25.
```
gradle wrapper        # ou copie le dossier gradle/ + gradlew du fabric-example-mod
./gradlew build       # jar dans build/libs/
```
Mets le jar dans `mods/` avec **Fabric API** et **Vivecraft** (même profil Fabric 26.3).

## Configuration
Config en jeu : Mod Menu -> GorillaVive (nécessite YetAnotherConfigLib + Mod Menu). L'écran suit la langue de Minecraft (anglais et français inclus).
`config/gorillavive.json` (créé au premier lancement) : `enabled`, `maxArmLength`, `velocityLimit`,
`maxJumpSpeed`, `jumpMultiplier`, `velocityWindow` (secondes), `gravity`, `groundFriction`, etc.

## Multijoueur
Le mod est optionnel des deux côtés, comme Vivecraft. Si le serveur l'a aussi, les joueurs qui ont le mod te voient
debout (sans la pose allongée) quand tu utilises la locomotion Gorilla. Les joueurs sans le mod te voient comme un joueur normal.

## Notes
- Actif seulement en VR, hors mode assis, et hors eau/lave/échelle/élytra/vol créatif/monture.
- La rotation au joystick est appliquée à chaque frame et pivote autour d'une main au contact d'un bloc (deux mains : le point entre elles). Sans main au contact, elle est centrée sur toi comme d'habitude. Désactivable dans la config.
- Hauteur de vue fixe (activée par défaut) : ta vue reste à une hauteur fixe au-dessus du sol, donc te baisser, te mettre sur la pointe des pieds ou sauter dans la vraie vie ne fait rien, et le saut et l'accroupissement réels de Vivecraft sont coupés tant que le mod est actif.
- Mains fantômes (activées par défaut) : les modèles de tes mains s'arrêtent contre les blocs pendant que tes vraies manettes continuent, comme dans Gorilla Tag. Affichage uniquement, désactivable dans la config.
- Pendant le mod, ton personnage est en pose « à quatre pattes » (hitbox 0,6) pour que le sol virtuel soit abaissé comme dans Gorilla Tag ; ton propre modèle est affiché debout (sans jambes visibles).
- Sur un serveur survie vanilla, rester suspendu en l'air longtemps peut déclencher le kick « floating too long ».
- Icône : mets ton propre `icon.png` dans `src/main/resources/assets/gorillavive/`.
