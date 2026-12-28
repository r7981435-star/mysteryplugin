# MysteryPlugin

**Current implementation: Quick Buy GUI prototype (v1.0.0)**

A Paper Minecraft plugin developed from the reference images supplied during this challenge. Each image is interpreted as a feature request, implemented, documented here, and released with an incremented version.

## Quick Buy

The first reference image showed a chest-style inventory titled **Quick Buy**. This version recreates the visible layout:

- `/quickbuy` (alias `/qb`) opens a 54-slot menu titled **Quick Buy**.
- The first row begins with Oak Leaves (64), Ender Pearls (16), and a Totem of Undying.
- The bottom toolbar shows Hopper, Ender Chest, Anvil, Oak Sign, Chest, and Blaze Rod icons.
- Menu items cannot be moved or taken.
- Shift-clicking player inventory items cannot insert them into the menu.
- The player's inventory remains accessible while the menu is open.

## Not implemented yet

The reference image does not reveal the behavior of the item buttons or toolbar icons. They are visual placeholders for now: this prototype does not charge currency, buy items, edit quick slots, or navigate categories. Those behaviors will be added when the visual requirements make them clear rather than guessed.

## Compatibility

- Target: Paper 26.4.1
- Java: 25
- Compatibility with other server versions is unverified.

## Build locally

```bash
mvn clean package
```

The JAR is generated in `target/`.

## Automatic releases

Every push to `main` starts GitHub Actions. The workflow calculates the next patch version from the latest release tag, builds with Java 25, and publishes the resulting JAR as a GitHub Release. Release tags use `vMAJOR.MINOR.PATCH`.

All plugin code and documentation are created using ChatGPT.
