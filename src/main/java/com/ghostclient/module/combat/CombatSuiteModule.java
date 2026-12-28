package com.ghostclient.module.combat;

import com.ghostclient.GhostClient;
import com.ghostclient.keybind.Keybind;
import com.ghostclient.module.Category;
import com.ghostclient.module.Module;
import com.ghostclient.module.ModuleManager;
import com.ghostclient.setting.BoolSetting;
import com.ghostclient.setting.ModeSetting;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Master combat switch. Enables only the selected combat modules, remembers which
 * modules were on before, restores those states on disable, and skips conflicting
 * combinations. Modules are toggled through the normal module state, so no extra
 * event listeners are ever registered.
 */
public final class CombatSuiteModule extends Module {
	private static final Logger LOGGER = LoggerFactory.getLogger("GhostClient/CombatSuite");

	private static final String[] ORDER = {
			"triggerbot", "kill_aura", "auto_swing", "auto_totem", "auto_armor", "auto_crystal", "auto_anchor",
			"auto_gg", "hit_sound", "combat_notifications", "combat_statistics"
	};

	private final ModeSetting preset = addSetting(
			new ModeSetting("preset", "Preset", "Custom", "Custom", "PvP", "Crystal", "Anchor", "Basic"));
	private final BoolSetting triggerbot = addSetting(new BoolSetting("triggerbot", "Triggerbot", false));
	private final BoolSetting killAura = addSetting(new BoolSetting("kill_aura", "Kill Aura", true));
	private final BoolSetting autoSwing = addSetting(new BoolSetting("auto_swing", "Auto Swing", false));
	private final BoolSetting autoTotem = addSetting(new BoolSetting("auto_totem", "Auto Totem", true));
	private final BoolSetting autoArmor = addSetting(new BoolSetting("auto_armor", "Auto Armor", true));
	private final BoolSetting autoCrystal = addSetting(new BoolSetting("auto_crystal", "Auto Crystal", false));
	private final BoolSetting autoAnchor = addSetting(new BoolSetting("auto_anchor", "Auto Anchor", false));
	private final BoolSetting autoGg = addSetting(new BoolSetting("auto_gg", "Auto GG", false));
	private final BoolSetting hitSound = addSetting(new BoolSetting("hit_sound", "Hit Sound", true));
	private final BoolSetting combatNotifications = addSetting(
			new BoolSetting("combat_notifications", "Combat Notifications", false));
	private final BoolSetting combatStatistics = addSetting(
			new BoolSetting("combat_statistics", "Combat Statistics", false));

	/** Enabled state of every managed module just before the suite was turned on. */
	private final Map<String, Boolean> previousStates = new HashMap<>();

	public CombatSuiteModule() {
		super("combat_suite", "Combat Suite",
				"Turns on selected combat modules and restores them when turned off.",
				Category.COMBAT, Keybind.NONE);
	}

	@Override
	protected void onEnabled() {
		GhostClient ghost = GhostClient.get();
		if (ghost == null) {
			return;
		}
		ModuleManager manager = ghost.getModuleManager();
		previousStates.clear();

		Map<String, Boolean> selection = resolveSelection();
		for (String id : ORDER) {
			Module module = find(manager, id);
			if (module != null) {
				previousStates.put(id, module.isEnabled());
			}
		}
		// Keep the individual switches in sync with a preset so the GUI shows the real selection.
		if (!"Custom".equals(preset.getValue())) {
			applySelectionToSwitches(selection);
		}

		Set<String> enabled = new LinkedHashSet<>();
		for (String id : ORDER) {
			if (!Boolean.TRUE.equals(selection.get(id))) {
				continue;
			}
			Module module = find(manager, id);
			if (module == null || module == this) {
				continue;
			}
			if (conflictsWithAny(id, enabled)) {
				LOGGER.info("Combat Suite skipped {} because of a conflicting module.", id);
				continue;
			}
			try {
				module.setEnabled(true);
				enabled.add(id);
			} catch (RuntimeException e) {
				LOGGER.error("Combat Suite could not enable {}; it stays off.", id, e);
				try {
					module.setEnabled(false);
				} catch (RuntimeException ignored) {
					// Already off.
				}
			}
		}

		// Turn off managed modules that were already on but conflict with the suite selection.
		for (String id : ORDER) {
			if (Boolean.TRUE.equals(selection.get(id))) {
				continue;
			}
			Module module = find(manager, id);
			if (module == null || !module.isEnabled() || !conflictsWithAny(id, enabled)) {
				continue;
			}
			try {
				module.setEnabled(false);
			} catch (RuntimeException e) {
				LOGGER.error("Combat Suite could not disable conflicting module {}.", id, e);
			}
		}
	}

	@Override
	protected void onDisabled() {
		GhostClient ghost = GhostClient.get();
		if (ghost == null) {
			previousStates.clear();
			return;
		}
		ModuleManager manager = ghost.getModuleManager();
		for (Map.Entry<String, Boolean> entry : previousStates.entrySet()) {
			Module module = find(manager, entry.getKey());
			if (module == null || module == this) {
				continue;
			}
			try {
				module.setEnabled(Boolean.TRUE.equals(entry.getValue()));
			} catch (RuntimeException e) {
				LOGGER.error("Combat Suite could not restore module {}.", entry.getKey(), e);
			}
		}
		previousStates.clear();
	}

	private Map<String, Boolean> resolveSelection() {
		Map<String, Boolean> selection = new HashMap<>();
		switch (preset.getValue()) {
			case "PvP" -> select(selection, "kill_aura", "auto_totem", "auto_armor", "hit_sound", "combat_notifications");
			case "Crystal" -> select(selection, "kill_aura", "auto_crystal", "auto_totem", "auto_armor", "hit_sound");
			case "Anchor" -> select(selection, "kill_aura", "auto_anchor", "auto_totem", "auto_armor", "hit_sound");
			case "Basic" -> select(selection, "auto_swing", "auto_totem", "auto_armor", "hit_sound");
			default -> {
				selection.put("triggerbot", triggerbot.getValue());
				selection.put("kill_aura", killAura.getValue());
				selection.put("auto_swing", autoSwing.getValue());
				selection.put("auto_totem", autoTotem.getValue());
				selection.put("auto_armor", autoArmor.getValue());
				selection.put("auto_crystal", autoCrystal.getValue());
				selection.put("auto_anchor", autoAnchor.getValue());
				selection.put("auto_gg", autoGg.getValue());
				selection.put("hit_sound", hitSound.getValue());
				selection.put("combat_notifications", combatNotifications.getValue());
				selection.put("combat_statistics", combatStatistics.getValue());
			}
		}
		return selection;
	}

	private static void select(Map<String, Boolean> selection, String... ids) {
		for (String id : ids) {
			selection.put(id, true);
		}
	}

	private void applySelectionToSwitches(Map<String, Boolean> selection) {
		triggerbot.set(Boolean.TRUE.equals(selection.get("triggerbot")));
		killAura.set(Boolean.TRUE.equals(selection.get("kill_aura")));
		autoSwing.set(Boolean.TRUE.equals(selection.get("auto_swing")));
		autoTotem.set(Boolean.TRUE.equals(selection.get("auto_totem")));
		autoArmor.set(Boolean.TRUE.equals(selection.get("auto_armor")));
		autoCrystal.set(Boolean.TRUE.equals(selection.get("auto_crystal")));
		autoAnchor.set(Boolean.TRUE.equals(selection.get("auto_anchor")));
		autoGg.set(Boolean.TRUE.equals(selection.get("auto_gg")));
		hitSound.set(Boolean.TRUE.equals(selection.get("hit_sound")));
		combatNotifications.set(Boolean.TRUE.equals(selection.get("combat_notifications")));
		combatStatistics.set(Boolean.TRUE.equals(selection.get("combat_statistics")));
	}

	private static boolean conflictsWithAny(String id, Set<String> enabled) {
		for (String other : enabled) {
			if (conflicts(id, other)) {
				return true;
			}
		}
		return false;
	}

	/** Pairwise conflicts that must never run at the same time. */
	static boolean conflicts(String a, String b) {
		if (a.equals(b)) {
			return false;
		}
		Set<String> pair = new HashSet<>();
		pair.add(a);
		pair.add(b);
		return pair.contains("triggerbot") && pair.contains("kill_aura")
				|| pair.contains("auto_crystal") && pair.contains("auto_anchor");
	}

	private static Module find(ModuleManager manager, String id) {
		for (Module module : manager.getModules()) {
			if (module.getId().equals(id)) {
				return module;
			}
		}
		return null;
	}
}
