# GorillaVive

Un addon **Vivecraft** pour **Fabric / Minecraft 26.3** qui remplace la marche par la locomotion de **Gorilla Tag**.

On pousse sur les blocs avec les mains pour se propulser, on s'accroche aux murs et aux plafonds, on se lance en lâchant.

Basé sur [Another-Axiom/GorillaLocomotion](https://github.com/Another-Axiom/GorillaLocomotion) (MIT) : `Player.cs` porté en Java.

English: [README.md](README.md)

## Fonctionnalités

- **Mouvement Gorilla Tag** : les collisions des mains sont calculées à chaque frame (sphères par défaut, cubes en option), avec le même glissement minimal au contact que l'original.
- **Hauteur de vue fixe** : ta vue reste à une hauteur fixe au-dessus du sol. Te baisser, te mettre sur la pointe des pieds ou sauter dans la vraie vie ne fait rien. Le saut et l'accroupissement réels de Vivecraft sont coupés tant que le mod est actif.
- **Mains fantômes** : les modèles de mains s'arrêtent contre les blocs pendant que tes vraies manettes continuent. Affichage uniquement.
- **Rotation au joystick fluide** : snap et rotation fluide sont appliqués à chaque frame. Quand une main touche un bloc, tu tournes autour de cette main (deux mains : le point entre elles). Sans main au contact, tu tournes autour de toi.
- **Coups et minage** : choisis quand couper le swing et le minage de Vivecraft (jamais, main vide au contact, au contact), pour continuer à frapper les mobs et casser des blocs avec des outils. Fonctionne aussi en créatif.
- **Retour au contact** : son de pas du bloc touché et vibration de la manette, pour chaque main.
- **Hitbox basse** : le joueur est en pose allongée (hitbox 0,6) pour abaisser le sol virtuel comme dans Gorilla Tag. Ton propre modèle reste debout.
- **Outils de debug** : état dans la barre d'action et boîtes de collision dessinées comme les hitbox vanilla (F3+B), avec des couleurs réglables.
- **Config en jeu** traduite en anglais et en français.

## Prérequis

- Minecraft 26.3
- Fabric Loader 0.19.0 ou plus récent, Java 25
- [Fabric API](https://modrinth.com/mod/fabric-api)
- [Vivecraft](https://modrinth.com/mod/vivecraft) (développé avec `26.3-1.3.17-fabric`)
- Optionnel, pour l'écran de config : [YetAnotherConfigLib](https://modrinth.com/mod/yacl) et [Mod Menu](https://modrinth.com/mod/modmenu)

## Installation

Mets le jar dans `mods/` avec Fabric API et Vivecraft, dans le même profil Fabric 26.3. Lance le jeu en VR.

## Compiler

Prérequis : JDK 25.

```
gradle wrapper
./gradlew build
```

Le jar est dans `build/libs/`.

## Configuration

En jeu : Mod Menu -> GorillaVive. L'écran a quatre catégories :

| Catégorie | Contenu |
| --- | --- |
| General | Mod activé/désactivé, hauteur de vue fixe, mains fantômes, coups et minage, son et vibration au contact |
| Movement | Rotation, lancer, physique (gravité, frottement, résistance de l'air), portée, adhérence et glissement |
| Body | Hauteur de tête, tailles des mains et de la tête, forme des colliders, ce qui bloque les tractions |
| Debug | Affichage d'état, boîtes de collision, couleurs |

Le fichier est `config/gorillavive.json`, créé au premier lancement.

## Multijoueur

Le mod est optionnel des deux côtés, comme Vivecraft. Si le serveur l'a aussi, les joueurs qui ont le mod te voient debout au lieu de la pose allongée. Les joueurs sans le mod te voient comme un joueur normal.

## Notes

- Actif seulement en VR, hors mode assis, et hors eau, lave, échelle, élytra, vol créatif et monture.
- Sur un serveur survie vanilla, rester longtemps en l'air peut déclencher l'expulsion « floating too long ».
- Choisir « Tête seulement » pour ce qui bloque les tractions accroche mieux en grimpant, mais ton corps peut finir dans des blocs et un serveur peut te repousser.
- Pour ajouter une icône, mets ton propre `icon.png` dans `src/main/resources/assets/gorillavive/`.

## Crédits

- [Another-Axiom/GorillaLocomotion](https://github.com/Another-Axiom/GorillaLocomotion) pour la locomotion d'origine (MIT)
- [Vivecraft](https://github.com/Vivecraft/VivecraftMod) pour la couche VR

## Licence

MIT.
