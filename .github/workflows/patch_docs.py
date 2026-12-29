from pathlib import Path

readme = Path("README.md")
text = readme.read_text(encoding="utf-8")
if "1.4.5 — Modular Widget System" not in text:
    old_row = "| [1.4](https://github.com/rafayxdProjects/wr4ith/releases/tag/v1.4) | 1.21.11 | Fabric | `wr4ith-1.4.jar` | Serious combat update: combat intelligence, combat profiles, 11 new combat and ESP modules. Latest. |"
    new_row = ("| [1.4.5](https://github.com/rafayxdProjects/wr4ith/releases/tag/v1.4.5) | 1.21.11 | Fabric | `wr4ith-1.4.5.jar` | Modular widget system: 16 HUD widgets, separate Widget Editor, presets and its own config. Latest. |\n"
               "| [1.4](https://github.com/rafayxdProjects/wr4ith/releases/tag/v1.4) | 1.21.11 | Fabric | `wr4ith-1.4.jar` | Serious combat update: combat intelligence, combat profiles, 11 new combat and ESP modules. |")
    text = text.replace(old_row, new_row, 1)
    text = text.replace("The source code in this repository is version 1.4.", "The source code in this repository is version 1.4.5.", 1)
    text = text.replace("The mod jar is written to `build/libs/wr4ith-1.4.jar`", "The mod jar is written to `build/libs/wr4ith-1.4.5.jar`", 1)
    text = text.replace("`fabric-api-0.141.7+1.21.11.jar` and `wr4ith-1.4.jar` in", "`fabric-api-0.141.7+1.21.11.jar` and `wr4ith-1.4.5.jar` in", 1)
    section = """## Added in 1.4.5 — Modular Widget System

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

"""
    text = text.replace("## Added in 1.2\n", section + "## Added in 1.2\n", 1)
    text = text.replace("├── hud/                 HudWidget, HudManager (HUD widgets and editor data)\n",
                        "├── hud/                 HudWidget, HudManager (old simple HUD widgets and old editor data)\n"
                        "├── widgets/             Widget, WidgetManager, WidgetRenderer, WidgetConfig, WidgetRegistry,\n"
                        "│                        WidgetCategory, WidgetStyle, WidgetEditorScreen + widget/ library\n", 1)
    readme.write_text(text, encoding="utf-8")

changelog = Path("CHANGELOG.md")
clog = changelog.read_text(encoding="utf-8")
if "## 1.4.5 — Modular Widget System" not in clog:
    entry = """## 1.4.5 — Modular Widget System

- New independent widget subsystem (`com.ghostclient.widgets`) with its own config file `config/ghostclient/widgets.json`. The ClickGUI, its Editor page and the menu look are not changed.
- New Widget Editor screen, opened with its own keybind (default **F7**, changeable in the editor without touching the ClickGUI keybind).
- Editor features: widget library sidebar by category, live HUD preview, drag to move, corner handle and slider to resize (0.5x to 2.5x), snap-to-grid, visibility switches, opacity slider, background slider, position sliders, reset one widget or all, style and accent selection, animations switch.
- 16 widgets: Player Status, Coordinates, Direction, Biome, Armor Status, Potion Effects, Inventory Preview, Target Information, Totem Counter, Combat Status, Speed, Movement Direction, FPS, Ping, Clock, Active Modules. Each shows live game data and has a compact dark design.
- Built-in layouts: Default, Compact, Combat, Minimal. Save, apply and delete your own named layouts in the editor.
- Styles: Ghost, Glass, Solid, Minimal. Accent colours: Icy Blue, Violet, Mint, Amber, Rose, Silver.
- Lightweight animations: short fade-in when a widget is enabled and smooth health bars. No heavy per-frame work.
- First start turns off the old simple HUD widgets one time to prevent duplicates. The old Editor page and the HUD master switch still work.
- Jar: `wr4ith-1.4.5.jar`.

"""
    clog = clog.replace("## 1.4 — Serious Combat Update\n", entry + "## 1.4 — Serious Combat Update\n", 1)
    changelog.write_text(clog, encoding="utf-8")
