package com.ghostclient.config;

import com.ghostclient.compat.AcProfile;

/**
 * Client-wide preferences that are not attached to a single module.
 */
public final class ClientSettings {
	public static final String[] SOUND_PRESETS = {"Chime", "Click", "Pop"};

	private String theme = "Dark";
	private boolean guiAnimations = true;
	private boolean soundsEnabled = true;
	private String soundPreset = "Chime";
	private double soundVolume = 70.0;
	private boolean notificationsEnabled = true;
	private boolean hudEnabled = true;
	private AcProfile compatProfile = AcProfile.OFF;

	public String getTheme() {
		return theme;
	}

	public void setTheme(String theme) {
		if (theme != null) {
			for (String allowed : new String[]{"Dark", "Charcoal", "Midnight"}) {
				if (allowed.equalsIgnoreCase(theme)) {
					this.theme = allowed;
					return;
				}
			}
		}
		this.theme = "Dark";
	}

	public boolean isGuiAnimations() {
		return guiAnimations;
	}

	public void setGuiAnimations(boolean guiAnimations) {
		this.guiAnimations = guiAnimations;
	}

	public boolean isSoundsEnabled() {
		return soundsEnabled;
	}

	public void setSoundsEnabled(boolean soundsEnabled) {
		this.soundsEnabled = soundsEnabled;
	}

	public String getSoundPreset() {
		return soundPreset;
	}

	public void setSoundPreset(String soundPreset) {
		if (soundPreset != null) {
			for (String allowed : SOUND_PRESETS) {
				if (allowed.equalsIgnoreCase(soundPreset)) {
					this.soundPreset = allowed;
					return;
				}
			}
		}
		this.soundPreset = SOUND_PRESETS[0];
	}

	public double getSoundVolume() {
		return soundVolume;
	}

	public void setSoundVolume(double soundVolume) {
		if (Double.isNaN(soundVolume)) {
			return;
		}
		double clamped = Math.max(0.0, Math.min(100.0, soundVolume));
		this.soundVolume = Math.round(clamped);
	}

	public boolean isNotificationsEnabled() {
		return notificationsEnabled;
	}

	public void setNotificationsEnabled(boolean notificationsEnabled) {
		this.notificationsEnabled = notificationsEnabled;
	}

	public boolean isHudEnabled() {
		return hudEnabled;
	}

	public void setHudEnabled(boolean hudEnabled) {
		this.hudEnabled = hudEnabled;
	}

	public AcProfile getCompatProfile() {
		return compatProfile;
	}

	public void setCompatProfile(AcProfile compatProfile) {
		this.compatProfile = compatProfile == null ? AcProfile.OFF : compatProfile;
	}

}
