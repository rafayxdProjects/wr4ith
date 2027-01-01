package com.ghostclient.widgets;

import com.ghostclient.widgets.widget.ActiveModulesWidget;
import com.ghostclient.widgets.widget.ArmorStatusWidget;
import com.ghostclient.widgets.widget.BiomeWidget;
import com.ghostclient.widgets.widget.CatWidget;
import com.ghostclient.widgets.widget.ClockWidget;
import com.ghostclient.widgets.widget.CombatStatusWidget;
import com.ghostclient.widgets.widget.CoordinatesWidget;
import com.ghostclient.widgets.widget.CpsWidget;
import com.ghostclient.widgets.widget.CrystalTimerWidget;
import com.ghostclient.widgets.widget.DirectionWidget;
import com.ghostclient.widgets.widget.FpsWidget;
import com.ghostclient.widgets.widget.InventoryPreviewWidget;
import com.ghostclient.widgets.widget.KeybindHudWidget;
import com.ghostclient.widgets.widget.KeystrokesWidget;
import com.ghostclient.widgets.widget.KillCounterWidget;
import com.ghostclient.widgets.widget.MovementDirectionWidget;
import com.ghostclient.widgets.widget.PearlTimerWidget;
import com.ghostclient.widgets.widget.PingWidget;
import com.ghostclient.widgets.widget.PlayerStatusWidget;
import com.ghostclient.widgets.widget.PotionEffectsWidget;
import com.ghostclient.widgets.widget.ServerInfoWidget;
import com.ghostclient.widgets.widget.SessionInfoWidget;
import com.ghostclient.widgets.widget.SpeedWidget;
import com.ghostclient.widgets.widget.TargetInformationWidget;
import com.ghostclient.widgets.widget.TntTimerWidget;
import com.ghostclient.widgets.widget.TotemCounterWidget;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Creates the initial widget library and the built-in layout presets. */
public final class WidgetRegistry {
	private static final Set<String> COMBAT_PRESET = Set.of(
			"player_status", "armor_status", "potion_effects", "inventory_preview",
			"target_information", "totem_counter", "combat_status", "active_modules",
			"kill_counter", "tnt_timer", "crystal_timer", "pearl_timer");
	private static final Set<String> MINIMAL_PRESET = Set.of(
			"coordinates", "direction", "biome", "speed", "fps", "ping", "clock", "session_info");

	private WidgetRegistry() {
	}

	public static List<Widget> createAll() {
		List<Widget> widgets = new ArrayList<>();
		// Player
		widgets.add(new PlayerStatusWidget());
		widgets.add(new CoordinatesWidget());
		widgets.add(new DirectionWidget());
		widgets.add(new BiomeWidget());
		widgets.add(new ArmorStatusWidget());
		widgets.add(new PotionEffectsWidget());
		widgets.add(new InventoryPreviewWidget());
		// Combat
		widgets.add(new TargetInformationWidget());
		widgets.add(new TotemCounterWidget());
		widgets.add(new KillCounterWidget());
		widgets.add(new TntTimerWidget());
		widgets.add(new CrystalTimerWidget());
		widgets.add(new CombatStatusWidget());
		// Movement
		widgets.add(new SpeedWidget());
		widgets.add(new MovementDirectionWidget());
		widgets.add(new PearlTimerWidget());
		widgets.add(new KeystrokesWidget());
		// System
		widgets.add(new FpsWidget());
		widgets.add(new PingWidget());
		widgets.add(new ClockWidget());
		widgets.add(new SessionInfoWidget());
		widgets.add(new ActiveModulesWidget());
		widgets.add(new KeybindHudWidget());
		widgets.add(new CpsWidget());
		widgets.add(new ServerInfoWidget());
		// Fun
		widgets.add(new CatWidget());
		return widgets;
	}

	/**
	 * Built-in layouts. Each layout holds one snapshot per widget, so applying it gives a
	 * complete, non-overlapping state. Built-in layouts cannot be deleted.
	 */
	public static Map<String, Map<String, WidgetConfig.Snapshot>> builtinLayouts(List<Widget> widgets) {
		Map<String, WidgetConfig.Snapshot> defaults = defaultSnapshots(widgets);
		Map<String, Map<String, WidgetConfig.Snapshot>> layouts = new LinkedHashMap<>();
		layouts.put("Default", defaults);

		Map<String, WidgetConfig.Snapshot> compact = new LinkedHashMap<>();
		for (Map.Entry<String, WidgetConfig.Snapshot> entry : defaults.entrySet()) {
			compact.put(entry.getKey(), entry.getValue().withScale(0.85F));
		}
		layouts.put("Compact", compact);

		Map<String, WidgetConfig.Snapshot> combat = new LinkedHashMap<>();
		for (Map.Entry<String, WidgetConfig.Snapshot> entry : defaults.entrySet()) {
			combat.put(entry.getKey(),
					entry.getValue().withEnabled(COMBAT_PRESET.contains(entry.getKey())));
		}
		layouts.put("Combat", combat);

		Map<String, WidgetConfig.Snapshot> minimal = new LinkedHashMap<>();
		for (Map.Entry<String, WidgetConfig.Snapshot> entry : defaults.entrySet()) {
			minimal.put(entry.getKey(), entry.getValue()
					.withEnabled(MINIMAL_PRESET.contains(entry.getKey()))
					.withScale(0.95F));
		}
		layouts.put("Minimal", minimal);
		return layouts;
	}

	public static Map<String, WidgetConfig.Snapshot> defaultSnapshots(List<Widget> widgets) {
		Map<String, WidgetConfig.Snapshot> defaults = new LinkedHashMap<>();
		for (Widget widget : widgets) {
			defaults.put(widget.getId(), new WidgetConfig.Snapshot(widget.isDefaultEnabled(), widget.getDefaultX(),
					widget.getDefaultY(), widget.getDefaultScale(), 1.0F, 0.85F));
		}
		return defaults;
	}
}
