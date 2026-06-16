# Minecraft Classic (Java, from scratch)

A faithful recreation of early Minecraft written in pure Java 17+ with LWJGL 3
(raw OpenGL — no game engine, no asset files: every texture is generated
procedurally at startup).

## Build

Requires JDK 17+ (toolchain resolves 21) and Gradle.

```
gradle fatJar
```

Produces `build/libs/minecraft-classic.jar` with all natives shaded in.

Run tests:

```
gradle test
```

## Run

```
java -jar build/libs/minecraft-classic.jar [--seed <seed>] [--width <px>] [--height <px>] [--fullscreen] [--username <name>]
```

Or during development: `gradle run`.

### Multiplayer

Run a headless dedicated server (no window, no GL/audio):

```
java -jar build/libs/minecraft-classic.jar --server [--port <n>] [--seed <seed>]
```

Connect a client, either from the **Multiplayer** button on the title screen
(type `host` or `host:port`) or directly:

```
java -jar build/libs/minecraft-classic.jar --connect <host[:port]> [--username <name>]
```

The server is authoritative: clients send move / dig / place / attack / chat
requests and receive streamed chunks, broadcast block changes, other players
and mobs, world time and their own health. Press **T** to chat, **Esc** to
disconnect.

## Controls

| Input | Action |
|---|---|
| Mouse | Look |
| W / A / S / D | Move |
| Space | Jump (hold in water to swim up) |
| Left Ctrl | Sprint |
| Left Shift | Sneak |
| Left mouse | Break block / attack mob (instant break in Creative) |
| Middle mouse | Pick block to hotbar |
| Right mouse | Place block / use (flip lever, press button, open furnace/chest, trade with a villager, light portal) |
| 1–9 / scroll | Select hotbar slot |
| E | Inventory (Creative menu in Creative mode) |
| Double-tap Space | Toggle flight (Creative); Space ascend / Shift descend |
| F3 + F4 | Toggle Survival/Creative |
| F5 | Cycle camera: first person → third-person back → third-person front |
| T | Chat (`/gamemode creative\|survival` in singleplayer) |
| Esc | Open/close pause menu (or close an open inventory; cancel chat) |

### Skin editor

The title screen's **Skin...** button opens an in-game skin editor: a rotating
3D model preview (drag to orbit, scroll to zoom) beside a 64×64 paint canvas with
pencil, eraser, flood-fill and eyedropper tools, an X-mirror toggle, an HSV color
picker with recent swatches, 32-deep undo/redo (Ctrl+Z / Ctrl+Y), and a slim-arm
(Alex) toggle. Skins save to `skins/<username>.png` (standard PNG, hand-painted —
no asset files) and load on start; **Import skin** / **Export PNG** use the native
file dialog. In multiplayer each player's skin is synced to everyone else.

### Creative mode

Pick the mode when creating a world, switch it any time from the in-world
**Options** screen, via **F3+F4**, or with `/gamemode creative`. Creative grants
flight, instant block breaking (no drops, no tool wear), an infinite tabbed item
menu (with a Search tab), invincibility, and a hidden health bar. Survival and
Creative inventories are stored separately and swap back when you switch.

The game opens on a title screen: **Singleplayer** lists save slots (create,
play or delete worlds), **Options** sets render distance, FOV and sound/music
volume. Each world is its own folder under `worlds/`, auto-saving every 5
minutes and on exit; the pause menu's *Save and Quit to Title* saves and
returns to the menu. Settings persist in `options.txt`.

All sound is synthesized at startup (no audio files): positional block
dig/place and footstep sounds per material, mob voices, hurt/death, explosions
and UI clicks via OpenAL. Audio disables itself cleanly if no device is found.

## Modding

The game loads mods from a `mods/` directory next to the working dir. A mod is a
jar with `META-INF/mod.json` (`{"entryClass": "..."}`) whose entry class
implements `com.minecraft.mod.ModEntry`; `onLoad(ModContext)` registers blocks,
items, recipes, entities and event handlers against the live game. Each jar gets
its own class loader, mods are dependency-sorted, and a failing mod is logged and
skipped rather than crashing the game. In-game, `/mod list` shows loaded mods.

A standalone IDE — the **Minecraft Mod Creator** — lives in the `creator/`
subproject:

```
gradle :creator:creatorJar
java -jar creator/build/libs/minecraft-mod-creator.jar
```

It is a dark-themed Swing app with a project file tree, an RSyntaxTextArea code
editor (Java/JSON highlighting, mod-API autocomplete, find/replace), a New Mod
wizard (blank / block / item / mob templates), a console, a pty4j-backed
terminal, a Problems panel fed by the compiler, and one-click compile-to-jar
(`Ctrl+B`) that drops the jar straight into the game's `mods/`. **Run ▶**
(`Ctrl+R`) compiles the mod and boots the *real* game in-process via
`GameLauncher`; **Hot Reload** (`Ctrl+Shift+H`) recompiles and swaps the mod
without restarting the world. (The emulated game opens in its own GLFW window
rather than drawing into the editor canvas — true in-canvas embedding would need
the JAWT/lwjgl3-awt bridge, which this project does not depend on.)

## Status

Playable survival loop: infinite heightmap terrain (hills, oceans, beaches,
trees, ores), chunk streaming, mining with tool tiers and durability,
crafting (2x2 + crafting table 3x3), player physics (gravity, jumping,
swimming, sprint/sneak, fall damage), health with hearts HUD and respawn,
day/night cycle with sun and moon, and a full bestiary: zombies (melee, burn
at dawn), skeletons (bow volleys), creepers (fuse + block-destroying
explosion), spiders (climb walls, hostile only in the dark) and slimes (hop
and split on death) spawn at night; pigs, cows, sheep (shear/regrow wool) and
chickens roam by day; zombie pigmen wander the Nether. Nether and End
dimensions with portals.

Redstone: dust carries a 0–15 signal (one level lost per block), driven by
levers, stone buttons, blocks of redstone and torches (which invert their
support block with the classic one-tick delay) to light redstone lamps.

Villages, villagers and raids: villages generate deterministically (≈1 in 10
of the 32×32-chunk "superchunks") in plains, desert, savanna, taiga and snowy
biomes, the centre biome choosing the build style (oak/cobblestone, sandstone
flat-roof, or spruce/cobblestone). A central well anchors four dirt-path arms
lined with houses, farms, a blacksmith (with a loot chest), a library and a
watchtower, each levelled into the terrain. Villagers wander to their
workstation by day, return to a bed at night, and flee zombies — who in turn
hunt and infect them into zombie villagers (cure with a Splash Potion of
Weakness then a Golden Apple). **Right-click a villager** to trade: farmers,
librarians, blacksmiths, butchers and clerics each offer profession trades for
emeralds, with reputation and *Hero of the Village* discounts. An iron golem
guards each village (build your own with four iron blocks in a T and a
pumpkin). Kill a pillager **captain** at an outpost tower to earn **Bad Omen**;
carry it into a village to trigger a three-wave **raid** of pillagers and
vindicators — survive all three for Hero of the Village (30% cheaper trades).

World persistence: a custom NBT-like binary format saves chunks (one gzipped
file per chunk), the player and world metadata, auto-saving every 5 minutes
and on exit. Multiple named worlds are managed from the title screen.

Menus and audio: title / world-select / create-world / direct-connect /
options / pause / death screens, plus a fully procedural OpenAL sound engine
(every clip generated from sine/square/noise synthesis).

Multiplayer: an authoritative headless TCP server with a length-framed binary
packet protocol. Clients log in, stream chunks around themselves, see other
players (rendered with a distinct skin) and mobs move with client-side
interpolation, and broadcast block edits and chat; the server owns world time,
mob AI and player health. Known simplifications for this milestone: per-player
inventories are client-local (block state itself is authoritative), and a death
respawns the player in place at full health (no separate respawn teleport).

Procedural texture atlas and mob skins — zero asset files. See `CLAUDE.md` for
the full feature roadmap.
