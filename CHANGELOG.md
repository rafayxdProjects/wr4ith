# Changelog

All versions of WR4ITH target **Minecraft 1.21.11** with the **Fabric** mod loader.
Required: Java 21, Fabric Loader 0.18+ and Fabric API 0.141.7+1.21.11.

## 1.8.1 — Human Aim and Module Completion

- **Human aim for Kill Aura and Triggerbot.** New `Human` rotation mode, now the default for both modules. When a new target appears the view waits a short reaction time (setting in ms), turns fast at first and slow near the target, adds a small overshoot that settles back, adds small camera noise, makes short random pauses, and rounds each turn to the mouse sensitivity step grid. It changes only the local view rotation. Kill Aura keeps `None`, `Snap` and `Smooth` modes; saved mode values load unchanged. Kill Aura adds `Reaction (ms)` and `Aim Jitter` settings. Triggerbot gains a `Rotation` mode (`None`, `Smooth`, `Human`), `Rotation Speed`, `Reaction (ms)` and `Aim Jitter` settings. Shared helper: `combat/HumanRotation`.
- **All 24 modules that 1.8 listed as not implemented are now modules (109 total).** No existing module, setting, keybind, category or config key was removed or renamed.
- Combat (4): **Criticals** (holds an attack, jumps once, sends the attack again while falling; no extra packets), **AutoShield** (raises a shield near a target or incoming projectile through the normal item use path), **Reach** (raises the local entity interaction range by the chosen extra, restored on disable; a server can still reject it), **Velocity** (scales knockback for the local player through a velocity hook; no packet is changed).
- Movement (4): **Fly** (local vanilla flying via abilities, restored on disable; servers may reject), **LongJump** (forward push on a normal jump), **NoSlow** (restores walking speed while using an item), **Jesus** (upward push at the water surface so you move across water).
- Render (2): **Chams** (vanilla glow outline on nearby entities, visible through walls; local state, restored on disable), **Fullbright** (writes the gamma option above its normal maximum through an accessor and restores the saved value on disable).
- Player (6): **InventoryCleaner** (drops junk stacks through the shared safe inventory path), **InventoryTweaks** (restocks low hotbar stacks from the main inventory), **AntiHunger** (sends an on-ground=false movement packet while sprinting through the compatibility gate), **FastUse** (lowers the local item use counter for food and potions), **FastPlace** (lowers the local place cooldown while holding a block), **AutoFish** (casts, reels on a bobber dip, recasts through the normal item use path).
- Misc (3): **BetterChat** (raises the chat history limit with a configured line count), **PacketLogger** (logs incoming and outgoing packet class names to the game log, rate capped, read-only), **WorldTime** (overlay panel with world day/time and the real clock).
- Fun (2): **FakePlayer** (one client-side fake player entity near you; combat target search ignores it), **CustomCape** (loads a 64x32 PNG cape from `config/wr4ith-cape.png` or a built-in cape; local skin hook only).
- Base Finding (3): **ChunkFinder** (marks loaded chunks that contain a chosen block: ancient debris, diamond ore, emerald ore or spawner), **CaveFinder** (marks underground air pockets with a solid roof and floor in loaded chunks), **TerrainAnalyzer** (overlay with terrain class, height range, flat and water share from loaded chunks).
- Mixins added: entity knockback hook (Velocity), item use counter accessor (FastUse), client item use cooldown accessor (FastPlace), raw option accessor (Fullbright), connection packet read hook (PacketLogger), local player skin hook (CustomCape). Existing chat hook now also sets the history limit (BetterChat); the attack hook asks Criticals before an attack is sent.
- Tests: `./gradlew clean build` passes; `compatSelfTest`: 82 checks; `moduleAuditSelfTest`: 2059 checks over 109 modules. In-game behaviour, the GUI, the new mixins in a live client and anti-cheat compatibility were not run-tested. All modules remain **Untested** in game.
- Version 1.8.1, jar `wr4ith-1.8.1.jar`.

## 1.8.0 — Module Expansion

- New categories: **MOVEMENT** and **BASE_FINDING** in the existing sidebar. Icons and category count use the existing GUI code; no GUI size, colour, layout or click behaviour changed. HUD widgets stay in the existing Widgets page (no second HUD framework and no duplicate module category).
- Combat additions (5): AimAssist (view rotation only), HoleFiller (fills safe holes near the target from your own blocks, real reach checks), HitSelect (cancels manual clicks until the attack cooldown is ready; automatic module attacks are not affected), AutoWeapon (selects the best hotbar weapon near a target), Offhand (keeps a chosen item in the offhand via the shared safe inventory path). Reused existing: AutoCrystal, AutoTotem, AutoTrap, Surround, SelfTrap, Triggerbot, Kill Aura and the rest of the 1.7 combat set.
- Movement additions (8): Sprint, Step (step-height attribute, restored on disable), SafeWalk (sneaks near ledges), HighJump, AirJump, Speed, Spider, ElytraFly. NoFall stays in Player. These modules change only local player state or velocity and send no extra packets; they are untested against servers.
- Render additions (4): Tracers, Nametags, Breadcrumbs, LogoutSpots. All are 2D overlays using the existing projection helper; LogoutSpots clears on world change. Reused existing: PlayerESP, StorageESP, ItemESP, HoleESP, BlockESP, ProjectileESP and Trajectory (Anarchy).
- Player additions (1): AutoEat (uses the normal item-use path for food when hunger is low). Reused: AutoRespawn, AutoReconnect, AutoArmor, InventorySort, NoFall.
- Misc additions (5): AntiAFK, ChatSuffix (outgoing chat text only, commands unchanged), ChatTimestamp (chat HUD display only), NameProtect (chat HUD display only), AutoDisconnect (health threshold). Reused: AutoGG (Combat), EntityAlerts (Anarchy), ChatSpammer, ServerInfo.
- Fun additions (1): Derp (view wobble/spin). Reused: SpinBot, DeathEffect, HitEffects and the rest of the FUN set.
- Base Finding additions (4): GeodeFinder (amethyst block scan of loaded chunks with purple chunk highlight, growth stage, distance, chunk borders and optional tracers), StructureFinder (structure starts from client chunk data), ChunkVisualizer (chunk border lines), ExplorationMap (session map of visited chunks). PortalESP already exists in Anarchy. GeodeFinder does not infer hidden bases: bud growth is shown as growth stage only.
- New HUD widgets (3) in the existing widget manager: Keystrokes, CPS, Server Info. They use the existing position/scale/opacity/visibility/save system and do not overlap by default.
- Compatibility labels: new enum `CompatStatus` (Tested, Partially Compatible, Unsupported, Untested) with `Module#getCompatStatus()`. Every module, old and new, currently reports **Untested** in game; see COMPATIBILITY.md.
- Not implemented and documented instead of faked: Criticals, AutoShield, Reach, Velocity (Combat); Fly, LongJump, NoSlow, Jesus (Movement); Chams, Fullbright (Render); InventoryCleaner, InventoryTweaks, AntiHunger, FastUse, FastPlace, AutoFish (Player); BetterChat, PacketLogger, WorldTime (Misc); FakePlayer, CustomCape (Fun); ChunkFinder, CaveFinder, TerrainAnalyzer (Base Finding). Reasons are in COMPATIBILITY.md.
- Tests: `./gradlew build` passes; `compatSelfTest`: 82 checks; `moduleAuditSelfTest`: 1669 checks over 85 modules including compatibility status presence. In-game behaviour, GUI and anti-cheat compatibility were not run-tested.
- Version 1.8.0, jar `wr4ith-1.8.0.jar`.

## 1.7.0 — Chaos Update

- New FUN category in the existing GUI sidebar (same style, size and navigation). It holds 11 new client-side visual modules: SpinBot, MobDance, FakeThunder, FireworkShow, Confetti, FakeLagVisual, AuraParticles, DeathEffect, HitEffects, KillEffects and FlightTrail. All effects are local particles, sounds or overlays; FakeLagVisual never touches the network. Each module has settings and clears its state on disable and world change.
- New modules: AutoRespawn, AutoReconnect (with a retry limit that resets after a join), AutoTool, InventorySort (sorts the main inventory with safe clicks while the inventory screen is open), DurabilityWarning (Render) and ServerInfo (Misc). Auto GG stays in Combat. Armor Status, Potion Effects and Direction HUD already exist as widgets and are not duplicated as modules.
- New HUD widgets through the existing widget system: Session Info, Kill Counter, Keybind HUD, Cat (new Fun widget group), TNT Timer, Crystal Timer and Pearl Timer. TNT Timer uses the real entity fuse; Crystal Timer shows nearby crystals and the time since the last one disappeared; Pearl Timer shows the time since a tracked pearl appeared. No timing data is invented.
- Session kill tracking for the Kill Counter widget is fed by the existing attack event; the world change clears it.
- No existing module, widget, setting, keybind, category name or config key was removed or renamed. The pre-existing Inventory Preview widget is kept; no new inventory display widget is added.
- Tests: `./gradlew build` passes; `compatSelfTest` and `moduleAuditSelfTest` pass for all 57 modules. In-game behaviour was not run-tested because no Minecraft client is available in this environment.
- Version 1.7.0, jar `wr4ith-1.7.0.jar`.

## 1.6.1 — Movement Prediction & Combat Reliability Update

- Movement diagnostics (`compat/MovementTracker`): tracks client position, ground state and ground-state changes; records server position/rotation corrections, reconciles the stored position to the server target, and flags prediction discrepancies above 0.25 blocks or 10 degrees. It only observes; it never changes movement or packets.
- Network reliability: position-packet rotation flags (`Y_ROT`, `X_ROT`) are now read correctly; correction events include ground state, latency and correction age; confirmation checks use a latency-aware delay (`compat/ConfirmationTiming`, base 8 ticks, capped at 40) so slow responses are not marked unconfirmed too early. Connection join/disconnect now clears pending checks and unconfirmed counters.
- Reach reliability: combat and block reach use the player's real `getEntityInteractionRange()` and `getBlockInteractionRange()`; Kill Aura and Triggerbot check entity hitbox reach before attacking, Auto Crystal uses the same entity reach and reports unconfirmed crystal placement, and block modules check real block reach.
- Combat fixes: Kill Aura tries a closer reachable target when the shared/most-prioritised target is outside reach; Triggerbot ignores armor stands and spectators; failed Auto Crystal, Auto Anchor, Bed Aura and Elytra firework attempts keep their configured delay so they do not retry every tick.
- Hotbar and state fixes: Auto Crystal, Bed Aura, Surround, Self Trap and Auto Trap select their item only after a valid target spot exists; Auto Trap no longer places a block in the local player's head space; Auto Totem/Auto Armor library checks for a leftover cursor item; Block ESP restarts its scan when the block list changes; Storage ESP pairs only real double chests and builds its table on first render; Auto Swing resets its timer on disable and world change.
- Stability: a module that fails during enable stays off and does not disable other modules; a module that fails during disable stays off; both failures are recorded in module diagnostics. Module notifications and toggle sounds fire only for an actual state change.
- Diagnostics: new combat-failure and network-error events (deduplicated once per second), module state summaries on world change/disconnect/stop, and a session summary with movement, profile and module-fault data in `config/ghostclient/diagnostics.log`.
- Tests: `./gradlew build` passes; `compatSelfTest` has 82 checks and new `moduleAuditSelfTest` has 901 headless checks (40 modules: ids, settings, enable, disable, null world change, failure handling). No Minecraft client or anti-cheat server was available, so in-game module behaviour was not run-tested.
- GUI categories, colours, widgets, module names, keybinds and saved config keys are unchanged.
- Version 1.6.1, jar `wr4ith-1.6.1.jar`.

## 1.6 — Anti-Cheat Compatibility & Anarchy Update

- New compatibility test framework (`compat/`): test profiles **Off**, **GrimAC**, **Vulcan** and **Spartan**. Profiles raise the minimum gap between automated actions, cap interaction reach, refuse non-vanilla movement packets (NoFall), use a longer inventory gap, and disable a module after repeated unconfirmed actions. They add no stealth or bypass logic.
- New Settings controls at the end of the existing Settings page: **Compat Profile** selector and per-profile diagnostic counts (actions, blocked, unconfirmed, corrections). The rest of the GUI, its categories, colours, positions and widgets are unchanged.
- Detailed diagnostics: automated actions are attributed to the ticking module; block, bed, anchor and inventory results are checked 8 ticks later for server rejection; server position and rotation corrections are logged and linked to recent module actions. Events go to the game log and `config/ghostclient/diagnostics.log`.
- Shared safe inventory path (`compat/SafeInventory`) for Auto Totem, Auto Armor and the Anarchy inventory helpers: own-inventory check, no open screen, minimum gap and confirmation check.
- Audit fixes: Kill Aura and Triggerbot use the shared one-action-per-tick claim; combat actions require the player's own screen handler; Auto Armor resets on world change.
- Config key `settings.compat_profile` is saved; old configs load with **Off**, so existing settings stay compatible.
- Build: `./gradlew build` passes and runs `compatSelfTest` (55 checks). In-game tests against GrimAC, Vulcan and Spartan were not run in this environment; no compatibility result is claimed. See `COMPATIBILITY.md`.
- Version 1.6, jar `wr4ith-1.6.jar`.

## 1.5 — Anarchy Update

- New Anarchy section in the existing WR4ITH menu: press Left Alt in game to open the menu on the Anarchy category, and press Left Alt or Esc again to close it. It uses the existing search, scrollable module list, expandable module settings and animations. No separate GUI is added. Key polling stops while any screen is open, so typing never opens it. The Right Shift menu and its keybind are unchanged.
- New Anarchy category with 10 modules: Auto Totem, Elytra Utilities, Hole ESP, Burrow ESP, Surround, Trajectory, Entity Alerts, Portal ESP, Inventory Utilities, World Information. Auto Totem, Hole ESP and Surround moved to the Anarchy category with unchanged module ids and settings.
- New modules: Elytra Utilities, Burrow ESP, Trajectory, Entity Alerts, Portal ESP, Inventory Utilities, World Information. Each has settings, cleanup on disable and world change, and safe local actions.
- Original GUI: new Widgets category with live preview, drag move, corner resize, visibility, scale, opacity, background and position sliders, styles, accent colours, snap-to-grid, animations and layout presets. It manages FPS, Coordinates, Inventory Preview, Totem Counter and the other 12 widgets. The separate F7 widget editor screen is removed; widget management now lives in this category. The old Editor page still edits the old simple HUD widgets.
- Added session diagnostics (`compat/ModuleDiagnostics`): module faults are recorded before the module is disabled and shown in the menu. Anarchy inventory actions use a minimum gap between actions and your own inventory only. No anti-cheat compatibility is claimed or tested.
- Version 1.5, jar `wr4ith-1.5.jar`.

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
