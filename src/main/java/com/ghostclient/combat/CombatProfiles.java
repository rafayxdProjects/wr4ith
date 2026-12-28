package com.ghostclient.combat;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Central combat profile definitions. Each profile selects a fixed, conflict-free set of
 * compatible combat modules. Custom uses the individual switches of the Combat Suite.
 */
public enum CombatProfiles {
	CRYSTAL_PVP("Crystal PvP",
			"combat_targeting", "combat_target_hud", "kill_aura", "auto_crystal", "surround",
			"auto_totem", "auto_armor", "totem_counter", "hit_sound"),
	ANCHOR_PVP("Anchor PvP",
			"combat_targeting", "combat_target_hud", "kill_aura", "auto_anchor", "surround",
			"auto_totem", "auto_armor", "totem_counter", "hit_sound"),
	SWORD_PVP("Sword PvP",
			"combat_targeting", "combat_target_hud", "kill_aura", "auto_totem", "auto_armor",
			"totem_counter", "hit_sound", "auto_gg"),
	DEFENSIVE("Defensive",
			"combat_targeting", "combat_target_hud", "auto_totem", "auto_armor", "surround",
			"totem_counter", "combat_notifications");

	/** Every module the profile system can turn on or off. */
	public static final String[] MANAGED = {
			"combat_targeting", "combat_target_hud", "kill_aura", "triggerbot", "auto_swing",
			"auto_crystal", "auto_anchor", "bed_aura", "surround", "self_trap", "auto_trap",
			"burrow", "anti_surround", "auto_totem", "auto_armor", "totem_counter",
			"auto_gg", "hit_sound", "combat_notifications", "combat_statistics"
	};

	public static final String CUSTOM = "Custom";

	private final String displayName;
	private final String[] modules;

	CombatProfiles(String displayName, String... modules) {
		this.displayName = displayName;
		this.modules = modules;
	}

	public String getDisplayName() {
		return displayName;
	}

	public Map<String, Boolean> selection() {
		Map<String, Boolean> selection = new LinkedHashMap<>();
		for (String id : MANAGED) {
			selection.put(id, false);
		}
		for (String id : modules) {
			selection.put(id, true);
		}
		return selection;
	}

	/** Resolves a preset setting value. Returns null for Custom or an unknown value. */
	public static CombatProfiles fromName(String name) {
		for (CombatProfiles profile : values()) {
			if (profile.displayName.equals(name)) {
				return profile;
			}
		}
		return null;
	}
}
