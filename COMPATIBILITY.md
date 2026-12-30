# WR4ITH 1.6 — Compatibility Testing

WR4ITH 1.6 adds test profiles and diagnostics for controlled private-server tests.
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
2. Start the game with `wr4ith-1.6.jar` and Fabric API. Open **Settings > Compat Profile**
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

- `./gradlew build` passes for WR4ITH 1.6.
- `compatSelfTest` passes 55 checks of the pure profile rules: profile selection,
  movement packet refusal, action and inventory gaps, reach cap, blocked-event
  deduplication, manual-action bypass, recent-action attribution, correction counters,
  unconfirmed counts, fail-safe thresholds, event bounds and separate per-profile stats.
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
