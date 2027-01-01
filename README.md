# WR4ITH

[![Latest release](https://img.shields.io/github/v/release/rafayxdProjects/wr4ith?label=release&color=4169E1)](https://github.com/rafayxdProjects/wr4ith/releases/latest)
[![Minecraft](https://img.shields.io/badge/Minecraft-1.21.11-62B47A)](https://www.minecraft.net)
[![Mod loader](https://img.shields.io/badge/Loader-Fabric-DBB69B)](https://fabricmc.net)
[![License](https://img.shields.io/github/license/rafayxdProjects/wr4ith?color=4169E1)](LICENSE)

A lightweight Minecraft **1.21.11 Fabric** ghost client for private testing worlds.
Small feature set, modular architecture, a three-panel dark menu, keybinds and a JSON config.

> Use this client only in private testing environments (singleplayer or a server you own).
> It never touches other players' inventories. Some modules change local movement, reach,
> knockback or item timing; those changes can be seen and rejected by a server. See
> COMPATIBILITY.md for each module.

## Releases

All versions are in [Releases](https://github.com/rafayxdProjects/wr4ith/releases).
Every version is built for **Minecraft 1.21.11** with the **Fabric** mod loader.
Install **Java 21**, **Fabric Loader 0.18+** and **Fabric API 0.141.7+1.21.11**.

| Version | Minecraft | Mod loader | Jar name | Summary |
| --- | --- | --- | --- | --- |
| [1.8.1](https://github.com/rafayxdProjects/wr4ith/releases/tag/v1.8.1) | 1.21.11 | Fabric | `wr4ith-1.8.1.jar` | Human aim for Kill Aura and Triggerbot, plus the 24 modules that 1.8 listed as not implemented (109 modules total). |
| [1.8](https://github.com/rafayxdProjects/wr4ith/releases/tag/v1.8.0) | 1.21.11 | Fabric | `wr4ith-1.8.0.jar` | Module Expansion: new Movement and Base Finding categories, Combat/Render/Player/Misc/Fun additions and 3 new HUD widgets. |
| [1.7](https://github.com/rafayxdProjects/wr4ith/releases/tag/v1.7.0) | 1.21.11 | Fabric | `wr4ith-1.7.0.jar` | Chaos Update: new FUN category with 11 visual modules, 6 useful modules and 7 new HUD widgets. |
| [1.6](https://github.com/rafayxdProjects/wr4ith/releases/tag/v1.6) | 1.21.11 | Fabric | `wr4ith-1.6.jar` | Anti-Cheat Compatibility & Anarchy Update: test profiles, diagnostics, safe inventory path and audit fixes. |
| [1.5](https://github.com/rafayxdProjects/wr4ith/releases/tag/v1.5) | 1.21.11 | Fabric | `wr4ith-1.5.jar` | Anarchy Update: Anarchy section in the WR4ITH GUI (Left Alt), 10 Anarchy modules and a Widgets category. |
| [1.4.5](https://github.com/rafayxdProjects/wr4ith/releases/tag/v1.4.5) | 1.21.11 | Fabric | `wr4ith-1.4.5.jar` | Modular widget system: 16 HUD widgets, separate Widget Editor, presets and its own config. |
| [1.4](https://github.com/rafayxdProjects/wr4ith/releases/tag/v1.4) | 1.21.11 | Fabric | `wr4ith-1.4.jar` | Serious combat update: combat intelligence, combat profiles, 11 new combat and ESP modules. |
| [1.3](https://github.com/rafayxdProjects/wr4ith/releases/tag/v1.3) | 1.21.11 | Fabric | `wr4ith-1.3.jar` | ESP expansion, combat expansion, Combat Suite, HUD switch. |
| [1.2](https://github.com/rafayxdProjects/wr4ith/releases/tag/v1.2) | 1.21.11 | Fabric | `wr4ith-1.2.jar` | Search, config profiles, HUD editor, toggle sounds, friends, themes. |
| [1.1](https://github.com/rafayxdProjects/wr4ith/releases/tag/v1.1) | 1.21.11 | Fabric | `wr4ith-1.1.jar` | Renamed to WR4ITH, `[WR4ITH]` notifications, fixes. |
| [1.0.0](https://github.com/rafayxdProjects/wr4ith/releases/tag/v1.0.0) | 1.21.11 | Fabric | `ghostclient-1.0.0.jar` | First release. |

See [CHANGELOG.md](CHANGELOG.md) for the changes in each version.
Download the newest jar from the [latest release](https://github.com/rafayxdProjects/wr4ith/releases/latest).
The source code in this repository is version 1.8.1.

## Build

Requirements: **JDK 21** and an internet connection for the first build.

```bash
./gradlew build
```

The mod jar is written to `build/libs/wr4ith-1.8.1.jar` (ignore the `-sources` jar).
On Windows use `gradlew.bat build`.

To try it in a development client:

```bash
./gradlew runClient
```

### Install

1. Install Fabric Loader 0.18 or newer for Minecraft 1.21.11.
2. Put `fabric-api-0.141.7+1.21.11.jar` and `wr4ith-1.8.1.jar` in `.minecraft/mods`.
3. Start the game.

## Usage

Press **Right Shift** in game to open or close the menu. The menu fades and scales in
and out when GUI Animations are on. The window has three panels:

- **Left sidebar**: logo and version, module categories (Combat, Player, Render, Misc, Anarchy, Fun, Movement, Base Finding),
  other pages (Editor, Configs, Friends, Settings), quick switches for Animations, Sounds
  and HUD, and your player profile.
- **Center panel**: search bar and module cards, or the content of the selected page.
- **Right panel**: settings for the selected module, or options for the selected page.

### Controls

- **Search modules**: click the search bar and type. Results update on every key press
  and include every category. Press `Esc` to clear the query, then again to leave the field.
- **Cards**: click a card to open it in the right panel. Click its switch to turn the
  module on or off. The switch animates when the state changes.
- **Module panel**: the switch toggles the module. Click the keybind pill, then press a
  key. `Esc`, `Delete` or `Backspace` clears a module keybind to `NONE`.
- **Settings**: click switches, drag sliders, click `<` / `>` to change modes, and click
  a text setting to type. `Esc` or `Enter` finishes.
- **Reset module settings** restores the defaults of that module's settings.
- `Esc` closes the right panel field or keybind capture first, then closes the menu.
  Changes are saved to `config/ghostclient.json`.
- Module keybinds work while no screen is open. Keybind toggles are saved immediately.

## Added in 1.8.1 — Human Aim and Module Completion

This update makes the head movement of Kill Aura and Triggerbot look human and adds the
modules that 1.8 documented as not implemented. No existing module, category, keybind,
config key or GUI element was removed or renamed. The GUI is unchanged.

- **Human aim**: Kill Aura and Triggerbot now default to the new `Human` rotation mode.
  It waits a short reaction time when a new target appears, turns fast at first and slow
  near the target, adds a small overshoot that settles, adds small camera noise, makes
  short random pauses, and rounds each turn to the mouse sensitivity step grid. It only
  changes your view; it does not attack and sends no packets. Kill Aura keeps `None`,
  `Snap` and `Smooth`; Triggerbot adds `None`, `Smooth` and `Human` plus speed, reaction
  and jitter settings. Kill Aura adds `Reaction (ms)` and `Aim Jitter`.
- **Combat**: Criticals, AutoShield, Reach, Velocity.
- **Movement**: Fly, LongJump, NoSlow, Jesus.
- **Render**: Chams (glow outline through walls), Fullbright.
- **Player**: InventoryCleaner, InventoryTweaks, AntiHunger, FastUse, FastPlace, AutoFish.
- **Misc**: BetterChat, PacketLogger, WorldTime.
- **Fun**: FakePlayer (client-side only), CustomCape (64x32 PNG or built-in cape).
- **Base Finding**: ChunkFinder, CaveFinder, TerrainAnalyzer.
- **Total**: 109 modules (Combat 28, Player 12, Render 16, Misc 10, Anarchy 10, Fun 14,
  Movement 12, Base Finding 7). All new modules are **Untested** in game; the risk notes
  for each module are in COMPATIBILITY.md.
- **Tests**: `./gradlew clean build` passes; `compatSelfTest` has 82 checks and
  `moduleAuditSelfTest` has 2059 checks over 109 modules. In-game behaviour, the GUI, the
  new mixins in a live client and anti-cheat compatibility were not run-tested.
- Version 1.8.1, jar `wr4ith-1.8.1.jar`.

## Added in 1.8.0 — Module Expansion

This update expands the existing client with new modules, two new categories and three
new widgets. No existing module, category name, keybind, config key, widget or GUI
dimension/colour was changed. The menu keeps its three-panel layout and style.

- **New categories**: Movement and Base Finding, added to the existing sidebar with
  matching icons. HUD widgets stay in the existing Widgets page, not in a new module
  category.
- **Combat**: AimAssist, HoleFiller, HitSelect, AutoWeapon, Offhand. AutoCrystal, AutoTotem,
  AutoTrap, Surround, SelfTrap and Triggerbot already existed and are reused.
- **Movement**: Sprint, Step, SafeWalk, HighJump, AirJump, Speed, Spider, ElytraFly.
  NoFall already exists in Player and stays there.
- **Render**: Tracers, Nametags, Breadcrumbs, LogoutSpots. PlayerESP, StorageESP, ItemESP,
  HoleESP, BlockESP, ProjectileESP and Trajectory (Anarchy) already existed and are reused.
- **Player**: AutoEat. AutoRespawn, AutoReconnect, AutoArmor, InventorySort and NoFall
  already existed and are reused.
- **Misc**: AntiAFK, ChatSuffix, ChatTimestamp, NameProtect, AutoDisconnect. AutoGG stays
  in Combat; EntityAlerts already exists in Anarchy.
- **Fun**: Derp. SpinBot, DeathEffect and HitEffects already existed and are reused.
- **Base Finding**: GeodeFinder, StructureFinder, ChunkVisualizer, ExplorationMap. PortalESP
  already exists in Anarchy. GeodeFinder scans only loaded chunks and shows the amethyst
  growth stage; bud growth does not prove player presence or a nearby base.
- **New widgets** in the existing widget system (custom X/Y, scale, opacity, saving):
  Keystrokes, CPS and Server Info.
- **Compatibility labels**: every module now reports a compatibility status (Tested,
  Partially Compatible, Unsupported, Untested). All modules are **Untested** in game
  because no Minecraft client or server was available here.
- **Tests**: `./gradlew build` passes; `compatSelfTest` has 82 checks and
  `moduleAuditSelfTest` has 1669 checks over 85 modules. In-game behaviour was not
  run-tested.
- Version 1.8.0, jar `wr4ith-1.8.0.jar`.

## Added in 1.7.0 — Chaos Update

This update adds a Fun category, new utility modules and new HUD widgets. Existing module
names, keybinds, saved config keys and the black and grey GUI design are unchanged.

- **New FUN category** in the existing sidebar, with the same style, dimensions and
  navigation as the other categories. It contains 11 client-side visual modules:
  SpinBot, MobDance, FakeThunder, FireworkShow, Confetti, FakeLagVisual, AuraParticles,
  DeathEffect, HitEffects, KillEffects and FlightTrail. All effects are local to your
  client; FakeLagVisual only draws an overlay and never touches the network.
- **New useful modules**: AutoRespawn and AutoReconnect (with a retry limit), AutoTool,
  InventorySort (sorts the main inventory while the inventory screen is open), and
  DurabilityWarning (Render). ServerInfo (Misc) shows the server address, ping and player
  count. Armor Status, Potion Effects and Direction HUD already exist as widgets and are
  not duplicated as modules.
- **New HUD widgets**: Session Info, Kill Counter, Keybind HUD, Cat, TNT Timer, Crystal
  Timer and Pearl Timer. TNT Timer reads the real fuse of nearby primed TNT; Crystal Timer
  shows nearby crystals and the time since one disappeared (no invented fuse time); Pearl
  Timer shows the time since a thrown pearl appeared. Widgets use the existing position,
  scale, opacity, visibility and save system.
- **Widget categories**: a Fun widget group for the Cat widget.
- Version 1.7.0, jar `wr4ith-1.7.0.jar`.

### Testing status (1.7.0)

- `./gradlew build` passes and runs `compatSelfTest` and `moduleAuditSelfTest` across all
  57 modules (ids, settings, enable, disable, null world change, failure handling).
- In-game tests were not run: this environment has no Minecraft client. Visual effects,
  widget rendering, AutoReconnect, AutoTool and InventorySort need an in-game check.

## Added in 1.6.1 — Movement Prediction & Combat Reliability Update

Technical reliability update. The GUI layout, categories, colours, widgets, module names,
keybinds and saved config keys are unchanged.

- **Movement diagnostics**: `compat/MovementTracker` tracks position, ground state and
ground-state changes. Server position and rotation corrections now include ground state,
latency, correction age and a prediction-discrepancy flag. It only observes; it never
changes movement or packets.
- **Network handling**: 1.21.11 position-packet rotation flags are read correctly.
Confirmation checks wait longer on high-latency connections (8 ticks base, capped at 40)
so delayed server responses are not marked unconfirmed too early. Joining or leaving a
server clears pending checks and unconfirmed counters.
- **Reach handling**: combat and block reach use the player's real interaction range
attributes. Kill Aura and Triggerbot check entity hitbox reach before an attack; Auto
Crystal uses the same entity reach and checks crystal placement; block modules use real
block reach. Kill Aura can use a closer reachable target when the shared target is out of
reach.
- **Combat and module fixes**: failed Auto Crystal, Auto Anchor, Bed Aura and Elytra
firework actions keep their delay instead of retrying every tick. Auto Crystal, Bed Aura,
Surround, Self Trap and Auto Trap select their item only after finding a valid spot. Auto
Trap no longer places a block in your own head space. Block ESP restarts a scan when the
block list changes. Storage ESP pairs only real double chests. Auto Swing resets on disable
and world change.
- **Failure safety**: a module that throws during enable stays off and does not disable
other modules. A module that throws during disable stays off. Both failures are recorded
in module diagnostics; toggle notifications and sounds fire only when the state really
changes.
- **Diagnostics log**: `config/ghostclient/diagnostics.log` now receives combat-failure
and network-error events (at most once per second), module state summaries on world
change, disconnect and stop, and a session summary with movement state and module faults.

### Testing status (1.6.1)

- `./gradlew build` passes. `compatSelfTest` runs 82 checks. `moduleAuditSelfTest` runs 901
  headless checks across all 40 modules: ids, settings, enable, disable, world change and
  failure handling.
- In-game tests were not run: this environment has no Minecraft client and no anti-cheat
  server. See [COMPATIBILITY.md](COMPATIBILITY.md).
- Jar: `wr4ith-1.6.1.jar`.

## Added in 1.6 — Anti-Cheat Compatibility & Anarchy Update

Technical compatibility update for controlled private-server testing. The menu layout,
categories, colours, positions and widgets are unchanged. The only UI addition is a
**Compat Profile** selector and three diagnostic lines at the end of the existing
Settings page.

### Test profiles

A profile makes automated actions more conservative for a test. It does not hide actions,
alter packets to avoid detection, or claim that a server accepts a module.

| Profile | Min action gap | Min inventory gap | Reach cap | NoFall movement packet | Disable after unconfirmed actions |
| --- | --- | --- | --- | --- | --- |
| Off | module delays | 60 ms | none | allowed | never |
| GrimAC | 100 ms | 80 ms | 4.5 | refused | 3 |
| Vulcan | 150 ms | 120 ms | 4.5 | refused | 3 |
| Spartan | 200 ms | 160 ms | 4.5 | refused | 2 |

- Saved as `settings.compat_profile` in `config/ghostclient.json`. Old configs load with **Off**.
- In a profile, automated attacks, block placements, item uses and block breaking share
  the minimum action gap. Inventory operations use the inventory gap. Interactions above
  the reach cap are refused. NoFall stays on but sends nothing. After the listed number
  of unconfirmed actions in a row, the module is disabled.

### Diagnostics

- Every automated action is attributed to the module that is ticking. Manual player
  actions are never blocked or counted.
- After a block placement, bed placement, anchor charge or detonation, or an inventory
  swap or drop, the client checks the expected result 8 ticks later. A missing result is
  logged as **unconfirmed** (a likely server rejection).
- Server position and rotation packets are logged as **corrections** and linked to the
  module that acted in the last 1.5 seconds. Large teleports and the first second after
  a world change are ignored.
- Events go to the game log and `config/ghostclient/diagnostics.log`. The Settings page
  shows counts for each test profile: actions, blocked, unconfirmed and corrections.
- These checks watch vanilla behaviour only. They show that a server rejected or
  corrected an action; they do not identify which anti-cheat plugin made the decision.

### Audit fixes

- NoFall is refused in test profiles. **Off** keeps the 1.5 behaviour.
- Auto Totem, Auto Armor and the Anarchy inventory helpers now share
  `compat/SafeInventory`: own-inventory check, no open screen, minimum gap and a
  confirmation check.
- Combat actions also check that no container screen handler is open.
- Kill Aura and Triggerbot now use the shared one-action-per-tick claim in `CombatManager`.
- Auto Armor resets its cooldown on world change and uses the shared inventory path.

### Testing status

- `./gradlew build` passes and runs `compatSelfTest` (55 checks of profile rules, counters
  and fail-safe logic).
- In-game tests against GrimAC, Vulcan and Spartan were not run: this environment has no
  Minecraft client and no anti-cheat server. No compatibility result is claimed. See
  [COMPATIBILITY.md](COMPATIBILITY.md) for the private-server test procedure.
- Jar: `wr4ith-1.6.jar`.

## Added in 1.5 — Anarchy Update

The original WR4ITH menu (Right Shift), its Editor page, modules and config stay intact.
This update adds an Anarchy section and a Widgets category to the same menu.

- **Anarchy section**: press **Left Alt** in game to open the WR4ITH menu on the Anarchy
  section. Press **Left Alt** or `Esc` again to close it. It uses the existing category
  page with search, expandable module settings, scrollable list and smooth animations.
  Key polling stops while any screen is open, so typing never opens it.
- **Anarchy category** (10 modules): Auto Totem, Elytra Utilities, Hole ESP, Burrow ESP,
  Surround, Trajectory, Entity Alerts, Portal ESP, Inventory Utilities, World Information.
  Auto Totem, Hole ESP and Surround moved from their old categories; their config ids stay
  the same, so saved settings still load.
- **Widgets category** in the original menu: manage all 16 widgets in one place. Live
  preview with drag and corner resize, visibility switches, scale, opacity, background and
  position sliders, styles, accents, snap-to-grid, animations and layout presets. The
  separate F7 widget screen is removed; widget management now lives in this category.
  FPS, Coordinates, Inventory Preview and Totem Counter are in the same widget list.
  The old Editor page still edits the old simple HUD widgets.
- **Stability and diagnostics**: module failures are recorded in a session diagnostics
  list and shown in the menu. Anarchy actions use safe inventory and item actions with
  a minimum gap, reach checks and a player-screen check. No anti-cheat compatibility is
  claimed; nothing here was tested against Grim or Vulcan.
- Jar: `wr4ith-1.5.jar`.

## Added in 1.4.5 — Modular Widget System

The ClickGUI (Right Shift), its Editor page and the menu look are unchanged. The widget
system is a separate package (`widgets`) with its own screen, keybind and config file.

- **Widget Editor**: press **F7** in game. It has a widget library sidebar, a live HUD
  preview, a settings panel, layout presets and a keybind button to change the F7 key
  (press the button, then press a key; Backspace resets it to F7).
- **Library**: Player (Player Status, Coordinates, Direction, Biome, Armor Status, Potion
  Effects, Inventory Preview), Combat (Target Information, Totem Counter, Combat Status),
  Movement (Speed, Movement Direction), System (FPS, Ping, Clock, Active Modules).
- **Per widget**: visibility, drag position (snap-to-grid in the preview), scale (0.5x to
  2.5x, use the corner handle or slider), opacity, background strength and reset.
- **Global look**: four styles (Ghost, Glass, Solid, Minimal), six accent colours,
  snap-to-grid and animations.
- **Presets**: built-in Default, Compact, Combat and Minimal layouts. Save your own layouts
  from the editor and load or delete them. Built-in presets cannot be deleted.
- **Saved config**: `config/ghostclient/widgets.json` stores positions, scales, visibility,
  opacity, background, style, accent, keybind, snap, animations and your presets.
- **First start**: the old simple HUD widgets (FPS, XYZ, Speed, Facing) turn off one time so
  nothing is shown twice. The old Editor page still works and can turn them back on.
  The sidebar **HUD** switch and Settings > HUD Overlay still hide the whole HUD.
- **Independent**: widgets read game data directly (shared combat target, inventory,
  modules) and do not change module code. Existing modules and overlays still work.

## Added in 1.2

| Feature | Where | Details |
| --- | --- | --- |
| Module Search | Center search bar | Instant search by name, id, description or category. Every word must match. |
| Config Profiles | Configs page | Save the full client state under a name, then load or delete it. Files are in `config/ghostclient/profiles/<name>.json`. |
| HUD Editor | Editor page | Shows FPS, Coordinates, Speed and Direction. Drag a widget in the preview to move it. Toggle each widget on the right. |
| Toggle Sounds | Settings page and sidebar | Plays a short generated sound when a module is toggled. Presets: Chime, Click, Pop. |
| Notifications | Settings page and sidebar | Turns the navy blue `[WR4ITH]` chat messages on or off. |
| GUI Animations | Settings page and sidebar | Smooth open and close animation. Can be switched off for an instant close. |
| Friend Manager | Friends page | Add or remove player names. Player ESP has a **Friend Filter** setting: All, Hide Friends, Only Friends. |
| Theme Selector | Settings page | Three themes: Dark, Charcoal and Midnight. |

## Added in 1.4 — Serious Combat Update

| Feature | Where | Details |
| --- | --- | --- |
| Combat Intelligence | Core (`combat` package) | Detects nearby entities each tick, scores them and shares one combat target between modules. One action per tick, so modules never conflict. |
| Combat Targeting | Combat | Priority (Distance / Lowest Health / Lowest Armor), Target Range, Players Only, Switch Delay (ms). Stable switching. |
| Combat Profiles | Combat > Combat Suite | Profiles: **Crystal PvP**, **Anchor PvP**, **Sword PvP**, **Defensive**, **Custom**. Applies compatible modules, skips conflicts, restores earlier states. Profile changes apply at once. |
| Conflict guard | Core | Conflicting modules turn each other off: Triggerbot / Kill Aura; Auto Crystal / Auto Anchor / Bed Aura; Surround / Self Trap / Burrow / Anti Surround. |
| Anchor ESP | Render | Highlights Respawn Anchors with charges. Settings: Range, Color, Style, Show Charges, Show Labels. |
| Hole ESP | Render | Finds safe holes with a solid or blast resistant floor and walls. Settings: Range, Color, Style, Walls, Floor, Show Labels. |
| Bed Aura | Combat | Places and explodes beds near the target in the Nether or End. Settings: Target Range, Players Only, Delay (ms), Min Self Distance. |
| Surround | Combat | Places blocks around your feet and head. Settings: Block (Obsidian / Crying Obsidian / Ender Chest), Head Ring, Delay (ms). |
| Self Trap | Combat | Surround plus a ceiling above your head. Settings: Block, Ceiling, Delay (ms). |
| Auto Trap | Combat | Traps the combat target with blocks around its feet, head and top. Settings: Target Range, Players Only, Block, Trap Top, Delay (ms). |
| Burrow | Combat | Places a block at your feet while standing on a solid block. Settings: Block, Only On Ground, Delay (ms). |
| Anti Surround | Combat | Breaks Obsidian, Crying Obsidian, Ender Chest and Respawn Anchor blocks around you. Settings: Range and block switches. |
| Totem Counter | Combat | Counts Totems of Undying in your inventory and offhand. Setting: Show Overlay. |
| Combat Target HUD | Combat | Shows the shared target: name, health, absorption, distance, armor. Settings: Health Bar, Show Distance, Show Armor. |
| Auto Crystal / Auto Anchor | Combat | Search real base and anchor positions near the target; check air space, entity space, reach and self distance. |
| Auto Totem | Combat | Does not swap the offhand while an offhand item is in use. Cooldown resets on world change. |

Every block action checks block state, entity space, reach and delay before it is sent.

## Added in 1.3

| Feature | Where | Details |
| --- | --- | --- |
| HUD switch | Sidebar `HUD` and Settings > HUD Overlay | Turns the whole in-game HUD overlay (FPS, XYZ, Speed, Facing) on or off. Saved as `hud_enabled`. |
| Crystal ESP | Render | Highlights End Crystals. Settings: Range, Color, Style (Outline / Fill / Both), Show Labels. |
| Item ESP | Render | Highlights dropped items. Settings: Range, Show Item Names, Filter Mode (All / Whitelist / Blacklist), Item Filter (comma-separated ids or names), Show Distance, Fill Boxes. |
| Projectile ESP | Render | Highlights arrows and other projectiles. Settings: Range, Color, Style, Show Trajectory, Trajectory Ticks, Show Names. |
| Spawner ESP | Render | Highlights mob spawners. Settings: Range, Color, Fill Boxes, Show Labels. |
| Block ESP | Render | Finds selected blocks with cached, time-sliced scanning (one chunk per tick). Settings: Range, Blocks (comma-separated ids), Color, Fill Boxes, Show Labels. |
| Storage ESP filters | Render | New container filters: Chests, Shulker Boxes, Barrels & Hoppers, Machines, Ender Chests & Shelf. |
| Auto GG | Combat | Sends a chat message after a victory line in chat. Settings: Message, Cooldown (s). The cooldown prevents duplicates. |
| Hit Sound | Combat | Plays a generated sound after a confirmed hit. Settings: Sound, Volume, Players Only. |
| Auto Totem | Combat | Swaps a Totem of Undying into your offhand. Settings: Only When Low, Health Threshold, Delay (ticks). |
| Auto Armor | Combat | Equips better armor from your inventory (uses real armor values). Setting: Delay (ticks). |
| Combat Notifications | Combat | Chat alerts for hits, kills and low health. Settings: Notify On Hit, Notify On Kill, Notify On Low Health, Low Health Threshold. |
| Combat Statistics | Combat | Tracks session kills, hits and deaths, with a small overlay. Setting: Show Overlay. |
| Auto Crystal | Combat | Places End Crystals on obsidian or bedrock under a target, then attacks crystals near the target. Settings: Target Range, Place Crystals, Break Crystals, Players Only, Delay (ms), Min Self Distance. |
| Auto Anchor | Combat | Charges a Respawn Anchor near a target with glowstone, then detonates it. Settings: Target Range, Charge With Glowstone, Detonate Anchors, Players Only, Delay (ms), Min Self Distance. |
| Combat Suite | Combat | Master module. Turns on only the selected combat modules, remembers previous states and restores them when turned off. Presets: Custom, PvP, Crystal, Anchor, Basic. |

Combat Suite rules:

- It only manages combat modules. It never enables every client module.
- Profiles select a fixed set of compatible modules. **Custom** uses the individual switches.
- Conflicts are skipped: Triggerbot with Kill Aura, Auto Crystal with Auto Anchor or Bed Aura,
  and Surround, Self Trap and Burrow with Anti Surround (and with each other are skipped too).
  If an unselected module that is already on conflicts with the selection, the suite turns
  it off and restores it when the suite is turned off.
- Modules are toggled through normal module state, so no extra event listeners are added.
- The profile system lives in `com.ghostclient.combat.CombatProfiles` and is shared by the suite.

## Modules

### Combat

| Module | Description | Settings |
| --- | --- | --- |
| Triggerbot | Attacks the entity under your crosshair once the attack cooldown is ready. | Min Cooldown, Players Only, Only Crits, Swing Hand |
| Auto Swing | Swings your hand automatically at a set interval. | Delay (ms), Only When Ready, Weapons Only |
| Kill Aura | Attacks the nearest valid target in range and turns toward it. **Private testing only.** | Range, Attacks / sec, Min Cooldown, Rotation, Rotation Speed, Players Only, Swing Hand |
| Auto GG | Sends a message after a confirmed victory. | Message, Cooldown (s) |
| Hit Sound | Plays a sound after confirmed hits. | Sound, Volume, Players Only |
| Auto Totem | Swaps a totem into the offhand. | Only When Low, Health Threshold, Delay (ticks) |
| Auto Armor | Equips better armor from your inventory. | Delay (ticks) |
| Combat Notifications | Chat alerts for combat events. | Notify On Hit, Notify On Kill, Notify On Low Health, Low Health Threshold |
| Combat Statistics | Session kills, hits and deaths. | Show Overlay |
| Auto Crystal | Crystal combat helper. **Private testing only.** | Target Range, Place Crystals, Break Crystals, Players Only, Delay (ms), Min Self Distance |
| Auto Anchor | Anchor combat helper. **Private testing only.** | Target Range, Charge With Glowstone, Detonate Anchors, Players Only, Delay (ms), Min Self Distance |
| Bed Aura | Places and explodes beds near the target in the Nether or End. **Private testing only.** | Target Range, Players Only, Delay (ms), Min Self Distance |
| Surround | Places blocks around your feet and head. | Block, Head Ring, Delay (ms) |
| Self Trap | Traps yourself with blocks and a ceiling. | Block, Ceiling, Delay (ms) |
| Auto Trap | Traps the target with blocks. **Private testing only.** | Target Range, Players Only, Block, Trap Top, Delay (ms) |
| Burrow | Places a block at your feet. **Private testing only.** | Block, Only On Ground, Delay (ms) |
| Anti Surround | Breaks surround blocks around you. **Private testing only.** | Range, Obsidian, Crying Obsidian, Ender Chest, Respawn Anchor |
| Combat Targeting | Shared target selection for combat modules. | Priority, Target Range, Players Only, Switch Delay (ms) |
| Combat Target HUD | Shows the shared target with health, distance and armor. | Health Bar, Show Distance, Show Armor |
| Totem Counter | Counts totems in your inventory and offhand. | Show Overlay |
| Combat Suite | Combat profiles with conflict handling and state restore. | Profile, individual module switches |

### Player

| Module | Description | Settings |
| --- | --- | --- |
| NoFall | Sends an on-ground packet while falling so the server resets fall distance. **Private testing only.** | Min Fall Distance |

### Render

| Module | Description | Settings |
| --- | --- | --- |
| Storage ESP | Highlights containers. Chests are yellow and double chests are one box. | Range, Show Labels, Show Distance, Fill Boxes, Chests, Shulker Boxes, Barrels & Hoppers, Machines, Ender Chests & Shelf |
| Entity ESP | Highlights living entities. | Range, Health Bar, Show Names, Show Distance, Fill Boxes |
| Player ESP | Highlights other players. | Range, Health Bar, Show Names, Show Distance, Fill Boxes, Friend Filter |
| Crystal ESP | Highlights End Crystals. | Range, Color, Style, Show Labels |
| Anchor ESP | Highlights Respawn Anchors and their charges. | Range, Color, Style, Show Charges, Show Labels |
| Hole ESP | Highlights safe holes with solid floor and walls. | Range, Color, Style, Walls, Floor, Show Labels |
| Item ESP | Highlights dropped items. | Range, Show Item Names, Filter Mode, Item Filter, Show Distance, Fill Boxes |
| Projectile ESP | Highlights projectiles and their path. | Range, Color, Style, Show Trajectory, Trajectory Ticks, Show Names |
| Spawner ESP | Highlights mob spawners. | Range, Color, Fill Boxes, Show Labels |
| Block ESP | Finds selected blocks with a cached scan. | Range, Blocks, Color, Fill Boxes, Show Labels |

### Misc

| Module | Description | Settings |
| --- | --- | --- |
| Chat Spammer | Repeats a custom message in chat. **Private testing only.** | Message, Interval (s), Started |

ESP is drawn as 2D screen-space rectangles, projected from the exact view and projection
matrices of the current world frame. Boxes are visible through walls.

## Config file

`config/ghostclient.json` stores:

- `gui_key` and the `modules` section (enabled state, keybind, every setting).
- `settings`: theme, GUI animations, sounds, sound preset, sound volume, notifications, HUD,
  and the compatibility test profile (`compat_profile`).
- `friends`: player names for the Player ESP friend filter.
- `hud`: visibility and normalized position of each HUD widget.

Old configs still load: missing sections keep their default values.
Profiles use the same JSON layout, so the main config can be copied into the profiles folder.

## Architecture

```
com.ghostclient
├── GhostClient          entry point; owns services and posts tick events
├── ClientHooks          registers each Fabric hook exactly once
├── combat/              CombatManager (shared targets, action slot, conflict table), CombatProfiles
├── event/               EventBus, TickEvent, Render2DEvent, WorldChangeEvent, AttackEvent, ChatMessageEvent
├── compat/              ModuleDiagnostics, AcProfile, ActionType, CompatState, CompatMonitor,
│                        MovementTracker, ConfirmationTiming, SafeInventory (profiles, diagnostics,
│                        movement observation, safe inventory path)
├── module/              Module, ModuleManager, Category + combat/player/render/misc/anarchy modules
├── setting/             BoolSetting, NumberSetting, ModeSetting, StringSetting
├── notify/              Notifier (centralized chat notifications)
├── sound/               SoundManager (generated toggle and hit sounds)
├── keybind/             Keybind, KeybindManager (Right Shift menu, Left Alt Anarchy section)
├── render/              RenderMatrices, EspRenderer, EspColors
├── hud/                 HudWidget, HudManager (old simple HUD widgets and old editor data)
├── widgets/             Widget, WidgetManager, WidgetRenderer, WidgetConfig, WidgetRegistry,
│                        WidgetCategory, WidgetStyle + widget/ library
├── friends/             FriendManager (friend list)
├── config/              ClientSettings, ConfigManager, ProfileManager
├── gui/                 ClickGui (with Anarchy and Widgets categories), GuiTheme, UiIcons
└── mixin/               WorldRendererMixin, ClientPlayerInteractionManagerMixin,
                         ClientPlayNetworkHandlerMixin, ChatHudMixin
```

- **One hook per event.** `ClientHooks` registers one tick callback, one HUD element and one
  shutdown callback. `ModuleManager` subscribes once to the event bus and dispatches to modules.
  `HudManager` gets the same render event after modules.
- **Independent modules.** Modules only use the base class, settings, the combat system and the
  shared render helpers. A module that throws during a tick, render, attack or chat event is logged
  and disabled.
- **Shared combat system.** `CombatManager` runs once per tick before the modules. It chooses one
  target from the Combat Targeting settings, shares it with combat modules, grants one interaction
  per tick and turns off conflicting modules when another one is enabled.
- **User actions only.** Chat notifications and toggle sounds are called from `Module.toggle()`,
  never from `setEnabled()`, so loading a config or a profile is silent.
- **Null-safe.** Every module checks for a player, world and screen state before acting, and
  clears caches on world change.
- **Lightweight.** Dependencies: Fabric Loader, Fabric API and libraries Minecraft already bundles.

## Versions

| Component | Version |
| --- | --- |
| Minecraft | 1.21.11 |
| Fabric Loader | 0.20.1 (requires 0.18+) |
| Fabric API | 0.141.7+1.21.11 |
| Yarn mappings | 1.21.11+build.6 |
| Fabric Loom | 1.14.10 |
| Gradle | 9.2.1 |
| Java | 21 |
