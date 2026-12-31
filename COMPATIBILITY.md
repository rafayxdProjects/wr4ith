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
