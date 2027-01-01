# WR4ITH 1.6.1 — Compatibility Testing

WR4ITH 1.6 adds test profiles and diagnostics for controlled private-server tests. WR4ITH
1.6.1 adds movement observation, latency-aware confirmation checks, real interaction-range
checks and more failure diagnostics.
The profiles do not hide actions, change packets to avoid detection, or bypass an
anti-cheat plugin. Use them only on a server you own or have permission to test on.

## Test profiles

| Profile | Min action gap | Min inventory gap | Reach cap | NoFall movement packet | Fail-safe after unconfirmed actions |
| --- | --- | --- | --- | --- | --- |
| Off | module delays | 60 ms | none | allowed | never |
| GrimAC | 100 ms | 80 ms | 4.5 | refused | 3 |
| Vulcan | 150 ms | 120 ms | 4.5 | refused | 3 |
| Spartan | 200 ms | 160 ms | 4.5 | refused | 2 |

- Change the profile in **Settings > Compat Profile** or with `settings.compat_profile`
  in `config/ghostclient.json`. Old configs load with **Off**.
- **Off** keeps the normal module delays and records diagnostics only.
- A non-Off profile slows or refuses automated actions and turns a module off after its
  listed number of unconfirmed actions in a row. NoFall stays enabled but is refused.
- Manual player actions are never blocked or counted.

## What the diagnostics mean

| Counter or event | Meaning |
| --- | --- |
| actions | Automated actions from a module that the active profile allowed. |
| blocked | An automated action refused by the profile. Repeated refusals of the same module and action are logged at most once per second. |
| unconfirmed | A predicted block or inventory result was not present 8 ticks after the action. This is a likely server rejection, a lag spike, or another player changing the block. |
| corrections | A server position or rotation packet moved the player or view. Linked to the module that acted in the last 1.5 seconds. Large teleports and the first second after a world change are ignored. |
| failsafe | The active profile disabled a module after repeated unconfirmed actions. |

Events are shown in the game log and appended to `config/ghostclient/diagnostics.log`.
A correction does not prove an anti-cheat plugin caused it. It only shows that the
server changed the client state. Check the server console or anti-cheat logs on your
test server to name the cause.

## Private-server test procedure

Do one clean session for each environment. Run the server and the client on machines
you control.

1. Start a private test server with one anti-cheat plugin (GrimAC, Vulcan or Spartan)
   and default configuration. Record the plugin version.
2. Start the game with `wr4ith-1.6.1.jar` and Fabric API. Open **Settings > Compat Profile**
   and select the matching profile. Close the menu to save the config.
3. Join the test server. Wait 5 seconds so the join corrections are ignored, then clear
   or note the current log.
4. Test modules one at a time, 30 to 60 seconds each:
   - Movement: **NoFall** (expect blocked actions in a profile; check for corrections in Off).
   - Inventory: **Auto Totem**, **Auto Armor**, **Elytra Utilities**, **Inventory Utilities**.
   - Block placement: **Surround**, **Self Trap**, **Auto Trap**, **Burrow**, **Bed Aura**.
   - Combat: **Kill Aura**, **Triggerbot**, **Auto Swing**, **Auto Crystal**, **Auto Anchor**.
   - Render and Anarchy information modules: check for errors and clean disable.
5. After each module, open **Settings** and record the counters for the matching profile.
   Copy `config/ghostclient/diagnostics.log` and the server log.
6. Test the profile fail-safe: repeat a block placement or swap that the server rejects
   and check that the module turns off after the listed count.
7. Repeat for each profile on its matching server. Compare the counters and the server
   logs. Use **Off** as the control run.

## Results in this build environment

| Environment | Tested in game | Result |
| --- | --- | --- |
| GrimAC | No | Not run: no Minecraft client and no GrimAC server in this environment. |
| Vulcan | No | Not run: no Minecraft client and no Vulcan server in this environment. |
| Spartan | No | Not run: no Minecraft client and no Spartan server in this environment. |

What was checked in this environment:

- `./gradlew build` passes for WR4ITH 1.6.1.
- `compatSelfTest` passes 82 checks of the pure rules: profile selection, movement packet
  refusal, action and inventory gaps, reach cap, blocked-event deduplication, manual-action
  bypass, recent-action attribution, correction counters, unconfirmed counts, fail-safe
  thresholds, event bounds, separate per-profile stats, latency-aware confirmation timing,
  movement tracking/reconciliation and diagnostic event deduplication.
- `moduleAuditSelfTest` passes 901 headless checks over all 40 registered modules: ids,
  setting validity, enable, disable, null world change and enable/disable failure handling.
  This does not test in-game module actions.
- Mixin targets were checked against the Minecraft 1.21.11 Yarn classes during the build.
  They were not run in a live client.

## Audit notes (1.6)

| Area | Finding | Action |
| --- | --- | --- |
| NoFall | Sends a non-vanilla on-ground movement packet every tick while falling. This is the highest-risk action for server corrections. | Refused in all non-Off profiles; still recorded and can be checked in Off. |
| Auto Totem | Swapped the offhand with a direct click and no shared gap or screen-handler check. | Uses `SafeInventory` with own-inventory check, no open screen, 60 ms base gap, profile gap and confirmation check. |
| Auto Armor | Sent three direct clicks without a shared gap or confirmation check; cooldown did not reset on world change. | Uses `SafeInventory`; cooldown resets on world change. |
| Anarchy inventory | Had its own gap logic separate from Auto Totem and Auto Armor. | `AnarchyInventory` now delegates to `SafeInventory`; one gap for all local inventory operations. |
| Combat actions | Checked `currentScreen == null` but not that the player's own screen handler was active. | `CombatHelper.canAct` now requires `currentScreenHandler == playerScreenHandler`. |
| Shared action slot | Kill Aura and Triggerbot did not use `CombatManager.tryClaimAction`, so another combat module could also act in the same tick. | Both now claim the tick action slot before attacking. |
| Conflict table | Existing conflict pairs remain active. Surround is in the Anarchy category but still uses the same combat manager claim. | No change to saved module ids or conflict rules. |
| GUI | Layout must stay intact. | No category or layout changes. Only Settings gets the profile selector and three diagnostic lines after the existing diagnostic text. |

## Audit notes (1.6.1)

| Area | Finding | Action |
| --- | --- | --- |
| Movement observation | Ground state and position were not tracked; correction events had no latency or prediction data. | `MovementTracker` now tracks ground changes, reconciles stored position to server corrections and flags prediction discrepancies above 0.25 blocks or 10 degrees. No movement or packet is changed. |
| Server correction packets | 1.21.11 rotation flags (`Y_ROT`, `X_ROT`) in position packets were not read. Large teleports and the first second after world change remain ignored. | Rotation is now included; correction events include ground, latency and correction age. |
| Delayed responses | Block/inventory confirmation was always 8 ticks, which can report false failures on a slow connection. | Delay is now 8 ticks plus one tick per 50 ms latency, capped at 40 ticks. |
| Connection changes | Pending checks and unconfirmed counts could survive a reconnect. | Join and disconnect clear them; disconnect/stop writes a session and module-state summary. |
| Reach checks | Target range was feet distance; entity attack range could be 6.0 and block reach used a fixed constant. | `CombatHelper` uses `getEntityInteractionRange()` and `getBlockInteractionRange()`; attacks check target hitbox reach. Settings and ranges are unchanged. |
| Kill Aura target | A shared/preferred target outside real reach blocked attacks on a closer reachable target. | Falls back to the nearest reachable target; the skipped out-of-reach attack is still logged when no target is reachable. |
| Failed actions | Auto Crystal, Auto Anchor, Bed Aura and Elytra firework could retry every tick when a use was not accepted. | The configured delay now applies after every attempt. |
| Hotbar and local state | Some modules changed the selected hotbar slot before finding a valid placement spot; Auto Trap could place a block in the local player's head space. | Item selection moved after spot validation; Auto Trap checks the player's head space. |
| Storage ESP | Static container table loaded block registries during module registration; adjacent single chests could be shown as a double chest. | Table is built on first render; pairs require matching LEFT/RIGHT chest type and facing. |
| Block ESP | Changing the block list could mix old pending scan results into the new scan. | A changed list resets the scan cache. |
| Module failure | A failed enable could leave a module marked on and disable conflicting modules; failed disable could leave it unchanged. | Failed enable stays off without disabling others; failed disable stays off; both are recorded. Toggle sound/notification only fires on an actual change. |
| Combat diagnostics | Attack reach skips and network errors had no dedicated events. | Added combat and network diagnostic events, deduplicated once per second and bounded by the existing 250-event limit. |
| Profiles | Existing profiles remain Off, GrimAC, Vulcan and Spartan. Matrix v8, Intave and NoCheatPlus profiles were not added because no server was available to test them; the GUI profile list is unchanged. | Remaining issue: add and test those profiles only when a test server is available. |


## WR4ITH 1.8 — Module compatibility labels

Every module has a label from `CompatStatus`: **TESTED**, **PARTIALLY COMPATIBLE**,
**UNSUPPORTED** or **UNTESTED**. The label is available on the module in code
(`Module#getCompatStatus()`). A module is only marked TESTED after it was run on a real
server; no server or Minecraft client was available for this release, so **all 85
modules (old and new) are UNTESTED in game**. The notes below say what each module is
designed to do and what it needs for a real test.

### New in 1.8 — all UNTESTED

| Category | Modules | Notes |
| --- | --- | --- |
| Combat | AimAssist, HoleFiller, HitSelect, AutoWeapon, Offhand | AimAssist changes view rotation only. HoleFiller uses real reach and the shared combat action claim. HitSelect filters only manual clicks. AutoWeapon changes the hotbar slot only. Offhand uses the shared safe inventory path. |
| Movement | Sprint, Step, SafeWalk, HighJump, AirJump, Speed, Spider, ElytraFly | Set local player state or velocity only, no extra packets. Expect server corrections for Step, HighJump, AirJump, Speed, Spider and ElytraFly until tested. |
| Render | Tracers, Nametags, Breadcrumbs, LogoutSpots | Client-side 2D overlays only. |
| Player | AutoEat | Uses the normal item-use path and the compatibility gate. |
| Misc | AntiAFK, ChatSuffix, ChatTimestamp, NameProtect, AutoDisconnect | ChatTimestamp and NameProtect change the chat HUD text only. ChatSuffix changes only your own outgoing chat text. AntiAFK and AutoDisconnect act on the local client. |
| Fun | Derp | Changes view rotation only. |
| Base Finding | GeodeFinder, StructureFinder, ChunkVisualizer, ExplorationMap | Uses only chunks the client already has loaded. GeodeFinder shows amethyst growth stage; it does not infer hidden bases or player activity. |

### Existing modules (1.7 and earlier) — all UNTESTED in game

Combat: triggerbot, auto_swing, kill_aura, auto_gg, hit_sound, auto_armor,
combat_notifications, combat_statistics, auto_crystal, auto_anchor, bed_aura, self_trap,
auto_trap, burrow, anti_surround, totem_counter, combat_targeting, combat_target_hud,
combat_suite.
Player: no_fall, auto_respawn, auto_reconnect, auto_tool, inventory_sort.
Render: storage_esp, entity_esp, player_esp, crystal_esp, anchor_esp, item_esp,
projectile_esp, spawner_esp, block_esp, durability_warning.
Misc: chat_spammer, server_info.
Anarchy: auto_totem, elytra_utilities, hole_esp, burrow_esp, surround, trajectory,
entity_alerts, portal_esp, inventory_utilities, world_information.
Fun: spinbot, mob_dance, fake_thunder, firework_show, confetti, fake_lag_visual,
aura_particles, death_effect, hit_effects, kill_effects, flight_trail.

Widgets (existing widget system, not modules) are also untested in game: the widget
manager provides custom X/Y, independent visibility, scale, opacity and saving.

### Requested modules not implemented in 1.8

| Module | Category | Reason |
| --- | --- | --- |
| Criticals | Combat | Needs a pre-attack jump injected into the attack path; Triggerbot already has an Only Crits option. Not added as a second path. |
| AutoShield | Combat | Shield raising needs timed item use and a shield state machine; not tested, so not added to avoid unstable use loops. |
| Reach | Combat | Would exceed the vanilla interaction range that the 1.6 compatibility layer enforces; deliberately not added. |
| Velocity | Combat | Needs client velocity or knockback packet handling; conflicts with the no-packet-manipulation rule. |
| Fly, LongJump, NoSlow, Jesus | Movement | Need larger movement changes (abilities, water and item-use physics) that could not be verified without a client. |
| Chams | Render | Needs a 3D entity render hook; the current render layer is 2D projection only. |
| Fullbright | Render | The gamma option is clamped to its vanilla maximum; a real override needs a lightmap hook. |
| InventoryCleaner, InventoryTweaks | Player | Would drop or move items; InventorySort and the safe inventory helpers already cover safe sorting. Not added to avoid item loss. |
| AntiHunger, FastUse, FastPlace | Player | Need packet timing changes; conflicts with the no-packet-manipulation rule. |
| AutoFish | Player | Needs bobber state detection that could not be tested here. |
| BetterChat, PacketLogger, WorldTime | Misc | BetterChat and WorldTime overlap with chat/client display options; PacketLogger needs a connection-level hook. Not added. |
| FakePlayer, CustomCape | Fun | FakePlayer needs a client-side player entity and CustomCape needs a 3D render hook; both need client testing. |
| ChunkFinder, CaveFinder, TerrainAnalyzer | Base Finding | ChunkFinder and ChunkVisualizer overlap; CaveFinder and TerrainAnalyzer need terrain sampling that is not clearly defined. GeodeFinder, StructureFinder, ChunkVisualizer and ExplorationMap cover the defined base-finding functions. |
