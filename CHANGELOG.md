# Changelog

All versions of WR4ITH target **Minecraft 1.21.11** with the **Fabric** mod loader.
Required: Java 21, Fabric Loader 0.18+ and Fabric API 0.141.7+1.21.11.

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
