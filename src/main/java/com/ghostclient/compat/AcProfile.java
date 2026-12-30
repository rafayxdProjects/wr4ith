package com.ghostclient.compat;

/**
 * Private-server compatibility test profiles.
 *
 * A profile only makes automated actions more conservative: it raises the minimum time
 * between actions, caps interaction distance, can refuse non-vanilla movement packets and
 * turns a module off after repeated unconfirmed actions. It adds no stealth or bypass
 * logic. A profile is a test setting, not a claim that a server accepts a module.
 */
public enum AcProfile {
	OFF("Off", 0, 0, 64.0, true, 0),
	GRIM("GrimAC", 100, 80, 4.5, false, 3),
	VULCAN("Vulcan", 150, 120, 4.5, false, 3),
	SPARTAN("Spartan", 200, 160, 4.5, false, 2);

	private final String displayName;
	private final int minActionIntervalMs;
	private final int minInventoryIntervalMs;
	private final double maxReach;
	private final boolean allowMovementPackets;
	private final int maxUnconfirmedBeforeDisable;

	AcProfile(String displayName, int minActionIntervalMs, int minInventoryIntervalMs, double maxReach,
			boolean allowMovementPackets, int maxUnconfirmedBeforeDisable) {
		this.displayName = displayName;
		this.minActionIntervalMs = minActionIntervalMs;
		this.minInventoryIntervalMs = minInventoryIntervalMs;
		this.maxReach = maxReach;
		this.allowMovementPackets = allowMovementPackets;
		this.maxUnconfirmedBeforeDisable = maxUnconfirmedBeforeDisable;
	}

	public String getDisplayName() {
		return displayName;
	}

	/** Minimum time between automated attack, place, break and use actions. */
	public int getMinActionIntervalMs() {
		return minActionIntervalMs;
	}

	/** Minimum time between automated inventory operations. */
	public int getMinInventoryIntervalMs() {
		return minInventoryIntervalMs;
	}

	/** Largest interaction distance allowed for automated actions. */
	public double getMaxReach() {
		return maxReach;
	}

	/** False when the profile refuses non-vanilla movement packets (for example NoFall). */
	public boolean allowsMovementPackets() {
		return allowMovementPackets;
	}

	/** 0 means never disable a module automatically. */
	public int getMaxUnconfirmedBeforeDisable() {
		return maxUnconfirmedBeforeDisable;
	}

	public boolean shouldFailSafe(int consecutiveUnconfirmed) {
		return maxUnconfirmedBeforeDisable > 0 && consecutiveUnconfirmed >= maxUnconfirmedBeforeDisable;
	}

	/** Cycles through the profiles in menu order. */
	public AcProfile next(int direction) {
		AcProfile[] values = values();
		return values[Math.floorMod(ordinal() + direction, values.length)];
	}

	/** Reads a saved profile by display name or enum name. Unknown values fall back to Off. */
	public static AcProfile fromName(String name) {
		if (name == null) {
			return OFF;
		}
		for (AcProfile profile : values()) {
			if (profile.displayName.equalsIgnoreCase(name) || profile.name().equalsIgnoreCase(name)) {
				return profile;
			}
		}
		return OFF;
	}
}
