# Changelog

All versions of WR4ITH target **Minecraft 1.21.11** with the **Fabric** mod loader.
Required: Java 21, Fabric Loader 0.18+ and Fabric API 0.141.7+1.21.11.

## 1.4.5 — Modular Widget System

- New independent widget subsystem (`com.ghostclient.widgets`) with its own config file `config/ghostclient/widgets.json`. The ClickGUI, its Editor page and the menu look are not changed.
- New Widget Editor screen, opened with its own keybind (default **F7**, changeable in the editor without touching the ClickGUI keybind).
- Editor features: widget library sidebar by category, live HUD preview, drag to move, corner handle and slider to resize (0.5x to 2.5x), snap-to-grid, visibility switches, opacity slider, background slider, position sliders, reset one widget or all, style and accent selection, animations switch.
- 16 widgets: Player Status, Coordinates, Direction, Biome, Armor Status, Potion Effects, Inventory Preview, Target Information, Totem Counter, Combat Status, Speed, Movement Direction, FPS, Ping, Clock, Active Modules. Each shows live game data and has a compact dark design.
- Built-in layouts: Default, Compact, Combat, Minimal. Save, apply and delete your own named layouts in the editor.
- Styles: Ghost, Glass, Solid, Minimal. Accent colours: Icy Blue, Violet, Mint, Amber, Rose, Silver.
- Lightweight animations: short fade-in when a widget is enabled and smooth health bars. No heavy per-frame work.
- First start turns off the old simple HUD widgets one time to prevent duplicates. The old Editor page and the HUD master switch still work.
- Jar: `wr4ith-1.4.5.jar`.

## 1.4 — Serious Combat Update

- New combat intelligence system (`CombatManager`): detects nearby entities, finds and scores combat targets, shares the target between modules, grants one interaction per tick and enforces conflict rules.
- New Combat Targeting module: Priority (Distance, Lowest Health, Lowest Armor), Target Range, Players Only, Switch Delay (ms). Stable target switching with a keep-current margin.
- New central combat profiles: Crystal PvP, Anchor PvP, Sword PvP, Defensive and Custom. Combat Suite now applies a profile, keeps the switches in sync, skips conflicts, restores earlier states and re-applies at once when the profile changes.
- Conflict guard: conflicting modules turn each other off (Triggerbot / Kill Aura; Auto Crystal / Auto Anchor / Bed Aura; Surround / Self Trap / Burrow / Anti Surround).
- New modules: Anchor ESP, Hole ESP, Bed Aura, Surround, Self Trap, Auto Trap, Burrow, Anti Surround, Totem Counter, Combat Target HUD and Combat Targeting.
- Auto Crystal: searches real obsidian or bedrock bases around the target and checks air space, entity space, reach and self distance.
- Auto Anchor: searches anchors around the target, closest first, and checks reach and self distance.
- Kill Aura: uses the shared combat target when Combat Targeting is on.
- Auto Totem: does not swap the offhand while an offhand item is in use; cooldown resets on world change.
- Every block action checks block state, entity space, reach and delay before it is sent. No packet spam.
- Jar: `wr4ith-1.4.jar`.

## 1.3 — Excellence Update

- HUD switch: sidebar `HUD` and Settings > HUD Overlay turn the in-game HUD (FPS, XYZ, Speed, Facing) on or off. Saved as `hud_enabled`.
- New ESP modules: Crystal ESP, Item ESP, Projectile ESP, Spawner ESP and Block ESP.
- Storage ESP: new container filters (Chests, Shulker Boxes, Barrels & Hoppers, Machines, Ender Chests & Shelf).
- New combat modules: Auto GG, Hit Sound, Auto Totem, Auto Armor, Combat Notifications, Combat Statistics, Auto Crystal and Auto Anchor.
- New Combat Suite master module with presets (Custom, PvP, Crystal, Anchor, Basic), conflict handling and state restore.
- Jar: `wr4ith-1.3.jar`.

## 1.2

- Module search in the center panel.
- Config profiles: save, load and delete named client states.
- HUD editor with draggable FPS, Coordinates, Speed and Direction widgets.
- Toggle sounds (Chime, Click, Pop).
- Notifications setting for `[WR4ITH]` chat messages.
- GUI animations switch.
- Friend manager and Player ESP friend filter.
- Theme selector (Dark, Charcoal, Midnight).
- Jar: `wr4ith-1.2.jar`.

## 1.1

- Renamed the jar and mod to WR4ITH (`wr4ith-1.1.jar`).
- Added the navy blue `[WR4ITH]` chat notifications.
- Added string settings.
- ESC clears a module keybind.
- Chat Spammer stops at once.
- Jar: `wr4ith-1.1.jar`.

## 1.0.0

- First release: click GUI, keybinds, JSON config.
- Combat: Triggerbot, Auto Swing, Kill Aura.
- Player: NoFall.
- Render: Storage ESP (yellow chests, double chests as one box), Entity ESP, Player ESP.
- Misc: Chat Spammer.
- Jar: `ghostclient-1.0.0.jar`.
