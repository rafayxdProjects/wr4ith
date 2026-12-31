package com.ghostclient.module.combat;

import com.ghostclient.GhostClient;
import com.ghostclient.combat.CombatManager;
import com.ghostclient.combat.CombatProfiles;
import com.ghostclient.keybind.Keybind;
import com.ghostclient.module.Category;
import com.ghostclient.module.Module;
import com.ghostclient.module.ModuleManager;
import com.ghostclient.setting.BoolSetting;
import com.ghostclient.setting.ModeSetting;
import com.ghostclient.setting.Setting;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.MinecraftClient;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Central combat profile module. A profile turns on a fixed set of compatible combat
 * modules, turns off conflicting modules, remembers which modules were on before and
 * restores those states on disable. Modules are toggled through normal module state, so
 * no extra event listeners are ever registered.
 */
public final class CombatSuiteModule extends Module {
	private static final Logger LOGGER = LoggerFactory.getLogger("GhostClient/CombatSuite");

	private final ModeSetting preset = addSetting(new ModeSetting("preset", "Profile",
			CombatProfiles.CUSTOM, CombatProfiles.CUSTOM,
			CombatProfiles.CRYSTAL_PVP.getDisplayName(), CombatProfiles.ANCHOR_PVP.getDisplayName(),
			CombatProfiles.SWORD_PVP.getDisplayName(), CombatProfiles.DEFENSIVE.getDisplayName()));

	private final Map<String, BoolSetting> switches = new LinkedHashMap<>();
	/** Enabled state of every managed module just before the profile was applied. */
	private final Map<String, Boolean> previousStates = new HashMap<>();
	private String appliedPreset;

	public CombatSuiteModule() {
		super("combat_suite", "Combat Suite",
				"Applies a combat profile to compatible modules and restores them when turned off.",
				Category.COMBAT, Keybind.NONE);
		// Switches are registered in profile order, so the GUI lists them in a stable order.
		addSwitch("combat_targeting", "Combat Targeting", true);
		addSwitch("combat_target_hud", "Combat Target HUD", true);
		addSwitch("kill_aura", "Kill Aura", true);
		addSwitch("triggerbot", "Triggerbot", false);
		addSwitch("auto_swing", "Auto Swing", false);
		addSwitch("auto_crystal", "Auto Crystal", false);
		addSwitch("auto_anchor", "Auto Anchor", false);
		addSwitch("bed_aura", "Bed Aura", false);
		addSwitch("surround", "Surround", false);
		addSwitch("self_trap", "Self Trap", false);
		addSwitch("auto_trap", "Auto Trap", false);
		addSwitch("burrow", "Burrow", false);
		addSwitch("anti_surround", "Anti Surround", false);
		addSwitch("auto_totem", "Auto Totem", true);
		addSwitch("auto_armor", "Auto Armor", true);
		addSwitch("totem_counter", "Totem Counter", true);
		addSwitch("auto_gg", "Auto GG", false);
		addSwitch("hit_sound", "Hit Sound", true);
		addSwitch("combat_notifications", "Combat Notifications", false);
		addSwitch("combat_statistics", "Combat Statistics", false);
	}

	private void addSwitch(String id, String name, boolean defaultValue) {
		switches.put(id, addSetting(new BoolSetting(id, name, defaultValue)));
	}

	@Override
	protected void onEnabled() {
		applyProfile();
	}

	@Override
	public void onTick(MinecraftClient client) {
		// Re-apply at once when the user changes the profile while the suite is on.
		if (!preset.getValue().equals(appliedPreset)) {
			restorePreviousStates();
			applyProfile();
		}
	}

	@Override
	protected void onDisabled() {
		restorePreviousStates();
	}

	private void restorePreviousStates() {
		GhostClient ghost = GhostClient.get();
		if (ghost == null || ghost.getModuleManager() == null) {
			previousStates.clear();
			appliedPreset = null;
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
		appliedPreset = null;
	}

	private void applyProfile() {
		GhostClient ghost = GhostClient.get();
		if (ghost == null || ghost.getModuleManager() == null) {
			return;
		}
		ModuleManager manager = ghost.getModuleManager();
		previousStates.clear();
		Map<String, Boolean> selection = resolveSelection();
		for (String id : CombatProfiles.MANAGED) {
			Module module = find(manager, id);
			if (module != null && module != this) {
				previousStates.put(id, module.isEnabled());
			}
		}
		// Keep the individual switches in sync with a profile so the GUI shows the real selection.
		if (CombatProfiles.fromName(preset.getValue()) != null) {
			for (Map.Entry<String, Boolean> entry : selection.entrySet()) {
				BoolSetting setting = switches.get(entry.getKey());
				if (setting != null) {
					setting.set(Boolean.TRUE.equals(entry.getValue()));
				}
			}
		}

		Set<String> enabled = new LinkedHashSet<>();
		for (String id : CombatProfiles.MANAGED) {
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
				if (module.isEnabled()) {
					enabled.add(id);
				}
			} catch (RuntimeException e) {
				LOGGER.error("Combat Suite could not enable {}; it stays off.", id, e);
				try {
					module.setEnabled(false);
				} catch (RuntimeException ignored) {
					// Already off.
				}
			}
		}

		// Turn off managed modules that conflict with the profile selection.
		for (String id : CombatProfiles.MANAGED) {
			if (Boolean.TRUE.equals(selection.get(id))) {
				continue;
			}
			Module module = find(manager, id);
			if (module == null || module == this || !module.isEnabled() || !conflictsWithAny(id, enabled)) {
				continue;
			}
			try {
				module.setEnabled(false);
			} catch (RuntimeException e) {
				LOGGER.error("Combat Suite could not disable conflicting module {}.", id, e);
			}
		}
		appliedPreset = preset.getValue();
	}

	private Map<String, Boolean> resolveSelection() {
		CombatProfiles profile = CombatProfiles.fromName(preset.getValue());
		if (profile != null) {
			return profile.selection();
		}
		Map<String, Boolean> selection = new LinkedHashMap<>();
		for (Map.Entry<String, BoolSetting> entry : switches.entrySet()) {
			Setting<?> setting = entry.getValue();
			selection.put(entry.getKey(), Boolean.TRUE.equals(setting.getValue()));
		}
		return selection;
	}

	private static boolean conflictsWithAny(String id, Set<String> enabled) {
		for (String other : enabled) {
			if (CombatManager.conflicts(id, other)) {
				return true;
			}
		}
		return false;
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
