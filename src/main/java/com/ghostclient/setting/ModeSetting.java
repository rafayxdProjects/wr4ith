package com.ghostclient.setting;

import java.util.Arrays;
import java.util.List;

public final class ModeSetting extends Setting<String> {
	private final List<String> modes;

	public ModeSetting(String id, String name, String defaultValue, String... modes) {
		super(id, name, defaultValue);
		this.modes = List.copyOf(Arrays.asList(modes));
		if (!this.modes.contains(defaultValue)) {
			throw new IllegalArgumentException("Default value '" + defaultValue + "' is not a valid mode");
		}
	}

	public List<String> getModes() {
		return modes;
	}

	@Override
	public void set(String value) {
		if (value != null && modes.contains(value)) {
			super.set(value);
		}
	}

	public void cycle(int direction) {
		int index = modes.indexOf(getValue());
		int next = Math.floorMod(index + direction, modes.size());
		super.set(modes.get(next));
	}

	@Override
	public String displayValue() {
		return getValue();
	}
}
