# TouchController Wayland GUI Support

Touch input for **vanilla Minecraft GUIs** (inventories, crafting tables, chests, menus, chat, buttons) on **Wayland**.
Minecraft **1.21.1**, Fabric. Requires [TouchController](https://github.com/TouchController/TouchController/).

## Why

Minecraft reads input through GLFW, and GLFW has no touch support at all. On Windows and X11 the OS emulates a
mouse from touches, so GUIs work there; on Wayland the compositor does not, and touches never reach `Mouse` or
`Screen`. TouchController works around this with its own native Wayland backend (`wl_touch`), but feeds those
pointers only into its own on-screen controls — while a GUI is open it drops them
(`RenderEvents.kt`: `if (GameState.inGui) touchStateModel.clearPointer()`).

This mod does not write its own Wayland code: it taps the same pointer stream TouchController already polls and
replays it as mouse events for the open screen.

## How it works

1. `WaylandPlatformMixin` (`remap = false`, target by class name) observes every message TouchController polls
   from `WaylandPlatform#pollEvent()`; the message itself is left untouched.
2. `TouchControllerBridge` reads the normalized (0..1) coordinates through reflection, so TouchController is
   not needed at compile time.
3. `TouchGuiController` turns them into `mouseClicked` / `mouseMoved` / `mouseDragged` / `mouseReleased` calls
   on the open `Screen`; a second finger scrolls (`mouseScrolled`).
4. The virtual mouse cursor follows the finger (`Mouse#x` / `Mouse#y`), so hover highlights and tooltips work;
   a small ring is drawn at the touch position.
5. Container screens (inventory, chests, crafting tables, the creative inventory) get the semantics of a mouse,
   not those of the game's own *Touch Mode*: a tap picks the stack up onto the cursor (its tooltip is shown
   while it floats), the next tap puts it down, a deliberate drag spreads it like a mouse drag. Vanilla touch
   mode is not used here because it never picks up on a tap and smears stacks one item at a time when a finger
   lingers over a slot. Its one good idea is kept: tapping next to the GUI closes it.
6. Press and hold a stack (as in Bedrock): a small bar appears above the slot, fills while the finger rests and
   follows a sideways movement of the finger; lifting it takes that many items onto the cursor. Java has no
   "take n items" click, so the amount is reached with the clicks a mouse has (take all / take half, then put
   one back at a time) within the same frame.
7. Item tooltips of container GUIs are drawn where the action bar is (bottom center, like the name of the held
   item) instead of under the finger - which would hide them. Only while the hover comes from a finger; a real
   mouse keeps vanilla tooltips.

A finger that was already down when the screen opened (e.g. the one that pressed a TouchController button which
opened the inventory) is ignored until released, so it cannot click inside the new GUI.

## Install

1. Minecraft 1.21.1 with Fabric Loader.
2. [Fabric API](https://modrinth.com/mod/fabric-api) and
   [Fabric Language Kotlin](https://modrinth.com/mod/fabric-language-kotlin) (needed by TouchController).
3. [TouchController](https://modrinth.com/mod/touchcontroller) (Fabric build), running with `glfw-wayland`.
4. This mod — download the jar from [Releases](../../releases) and put it into `mods/`.
5. Optional: [Mod Menu](https://modrinth.com/mod/modmenu) for a settings screen in game (Mods → this mod → Configure).

## Settings

In game through Mod Menu (changes apply immediately), or in `config/touchcontroller-gui.json`
(created on first launch; restart the game after editing the file):

| Option | Default | Description |
| --- | --- | --- |
| `enabled` | `true` | Touch input in GUIs |
| `moveVirtualCursor` | `true` | Move the virtual mouse cursor with the finger (hover, tooltips) |
| `showTouchIndicator` | `true` | Draw a ring at the touch position |
| `twoFingerScroll` | `true` | Second finger scrolls the widget under the first one |
| `scrollSensitivity` | `1.0` | Scroll speed, a negative value inverts the direction |
| `clickButton` | `0` | Emulated mouse button: `0` left, `1` right, `2` middle |
| `dragThreshold` | `8.0` | Scaled pixels a finger has to travel before its movement counts as a drag (`0` disables) |
| `tapOutsideCloses` | `true` | Tapping next to a container GUI closes it |
| `heldItemTooltip` | `true` | Tooltip of the item picked up with a finger while it floats on the cursor |
| `longPressSplit` | `true` | Press and hold a stack in a container GUI to pick up part of it |
| `longPressMillis` | `500` | How long the finger has to rest for that |
| `actionBarTooltips` | `true` | Item tooltips of container GUIs appear on the action bar instead of under the finger |
| `debugLogging` | `false` | Log every touch event |

## Build

```bash
./gradlew build   # build/libs/touchcontroller-wayland-gui-support-<version>.jar
./gradlew test    # unit tests of the touch -> mouse logic
```

Java is set up the same way as in TouchController: the build runs on **JDK 25** (Fabric Loom 1.19 requires it,
`gradle/gradle-daemon-jvm.properties` tells Gradle to pick an installed one), while the mod itself is compiled
for **Java 21** (`--release 21`), the version Minecraft 1.21.1 runs on.

Development happens on the `dev` branch (pull requests go there); `main` only receives releases. Every push to
`main` is built and published as a GitHub release tagged `v<mod_version>`; bump `mod_version` in
`gradle.properties` to publish a new one.

## Limitations

- Wayland only, through TouchController's Wayland backend. On X11 the mod stays inactive until TouchController
  supports X11.
- Coordinates are normalized the same way TouchController does it for its own controls (framebuffer size), so
  fractional HiDPI scaling may be slightly off.
- Run the game in fullscreen, as with TouchController itself.

## Troubleshooting

The log on startup contains:

```
[TouchController GUI] Loaded (enabled: true, touchcontroller: true, wayland tap: true)
```

`touchcontroller: false` — TouchController is not installed. `wayland tap: false` — TouchController's
`WaylandPlatform` class was not found (wrong TouchController build or version, or the game does not run with
`glfw-wayland`). Set `"debugLogging": true` to log every touch event.

## License

LGPL-3.0-or-later, see [LICENSE](LICENSE). The icon is TouchController's icon with the Wayland logo (Ken Vermette) in the corner.
