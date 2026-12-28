package com.ghostclient.module.combat;

import com.ghostclient.keybind.Keybind;
import com.ghostclient.module.Category;
import com.ghostclient.module.Module;
import com.ghostclient.setting.BoolSetting;
import com.ghostclient.setting.ModeSetting;
import com.ghostclient.setting.NumberSetting;

/**
 * Settings for the shared combat target system. While this module is on, all combat
 * modules use the same target chosen by CombatManager. When it is off, each module
 * picks its own nearest target.
 */
public final class CombatTargetingModule extends Module {
	private final ModeSetting priority = addSetting(
			new ModeSetting("priority", "Priority", "Distance", "Distance", "Lowest Health", "Lowest Armor"));
	private final NumberSetting targetRange = addSetting(
			new NumberSetting("range", "Target Range", 8.0, 3.0, 16.0, 0.5));
	private final BoolSetting playersOnly = addSetting(
			new BoolSetting("players_only", "Players Only", true));
	private final NumberSetting switchDelay = addSetting(
			new NumberSetting("switch_delay", "Switch Delay (ms)", 300.0, 0.0, 1000.0, 50.0));

	public CombatTargetingModule() {
		super("combat_targeting", "Combat Targeting",
				"Shares one combat target and target switching rules between combat modules.",
				Category.COMBAT, Keybind.NONE);
	}

	public String getPriority() {
		return priority.getValue();
	}

	public double getTargetRange() {
		return targetRange.getValue();
	}

	public boolean isPlayersOnly() {
		return playersOnly.getValue();
	}

	public double getSwitchDelayMs() {
		return switchDelay.getValue();
	}
}
