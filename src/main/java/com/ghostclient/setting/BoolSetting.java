package com.ghostclient.setting;

public final class BoolSetting extends Setting<Boolean> {
	public BoolSetting(String id, String name, boolean defaultValue) {
		super(id, name, defaultValue);
	}

	public void toggle() {
		set(!getValue());
	}

	@Override
	public String displayValue() {
		return getValue() ? "On" : "Off";
	}
}
