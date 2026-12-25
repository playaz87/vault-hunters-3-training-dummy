# Vault Hunters 3 Training Dummy Mob Types

A Forge mod for the Vault Hunters: 3rd Edition ReMastered modpack (Minecraft
1.18.2). It lets the Vault Dummy stand in for a mob type, so gear affixes that
add damage against a type of mob can be tested on it.

Right-click a placed Vault Dummy to choose what it counts as:

- **Vault mob groups** (any number): Horde, Assassin, Tank, Dungeon, Dweller,
  Champion, Nether, Greed Mob.
- **Creature type** (one): Undead, Arthropod, Illager.

The chosen types are shown above the dummy, and stay with it when it is picked
up and placed again. Sneaking, spawn eggs and name tags work on the dummy as
they always did.

A Champion dummy gets no champion aura or damage reduction. A dummy with any
type set does not count towards "deal damage" tasks. Greed tree nodes that look
for a real Greed mob (Bounty Hunter, All Damage to Greed Mobs) are not covered.

This is an unofficial fan project, not affiliated with or endorsed by the Vault
Hunters team. It contains no Vault Hunters code or assets.

## Installing

1. Download the JAR from the
   [latest release](https://github.com/playaz87/vault-hunters-3-training-dummy/releases/latest).
2. With the game closed, put it in the pack instance's `mods/` folder.
3. On a server, put the same JAR in the server's `mods/` folder and restart it.

The server needs the mod for anything to happen; in single-player your own game
is the server. Nobody is refused a connection:

- Server has it, you do not: right-clicking the dummy steps through the types
  one at a time.
- You have it, the server does not: the dummy behaves as normal and you are
  told why.

If you play on a server you do not run, check that extra client mods are
allowed there.

## Building

    ./gradlew build

The JAR is written to `build/libs/`. The Vault Hunters JAR is a compile-only
dependency fetched by Gradle from CurseForge; it is never part of this
repository or of the built mod.

## Licence

MIT. See [LICENSE](LICENSE).
