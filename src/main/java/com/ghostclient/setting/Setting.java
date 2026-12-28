package com.ghostclient.setting;

public abstract class Setting<T> {
	private final String id;
	private final String name;
	private final T defaultValue;
	private T value;

	protected Setting(String id, String name, T defaultValue) {
		this.id = id;
		this.name = name;
		this.defaultValue = defaultValue;
		this.value = defaultValue;
	}

	public String getId() {
		return id;
	}

	public String getName() {
		return name;
	}

	public T getValue() {
		return value;
	}

	public T getDefaultValue() {
		return defaultValue;
	}

	public void set(T value) {
		this.value = value;
	}

	public void reset() {
		set(defaultValue);
	}

	/**
	 * Text shown next to the setting in the GUI.
	 */
	public abstract String displayValue();
}
