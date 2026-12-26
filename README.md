# Vault Hunters 3 Training Dummy Mob Types

A Forge mod for the Vault Hunters: 3rd Edition ReMastered modpack (Minecraft
1.18.2). It lets the Vault Dummy stand in for a mob type, so gear affixes that
add damage against a type of mob can be tested on it.

Right-click a placed Vault Dummy to choose what it counts as:

- **Mob type** (one): Horde, Assassin, Tank, Dungeon or Dweller.
- **Champion**: on top of any mob type.
- **Mob** (optional): a specific mob from the chosen type's list, as the pack's
  own config has it. The dummy takes that mob's look and its base armour. The
  armour pieces a real mob may spawn wearing are random and are not applied.
- **Baby**: for a mob that has a baby form. The dummy is drawn as the baby and
  has a baby's hitbox, for practising hits on small mobs.

The Vault itself only lets the dummy look like a few humanoid mobs. Any mob in
the lists can be picked here; ones that are not humanoid stand still instead of
reacting to hits.

The chosen types are shown above the dummy, and everything stays with it when
it is picked up and placed again. Sneaking, spawn eggs and name tags work on
the dummy as they always did; a spawn egg replaces a picked mob.

A Champion dummy gets no champion aura or damage reduction. A dummy with any
type set does not count towards "deal damage" tasks.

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
- The two have different versions: treated as the other side not having it.

If you play on a server you do not run, check that extra client mods are
allowed there.

## Building

    ./gradlew build

The JAR is written to `build/libs/`. The Vault Hunters JAR is a compile-only
dependency fetched by Gradle from CurseForge; it is never part of this
repository or of the built mod.

## Licence

MIT. See [LICENSE](LICENSE).
