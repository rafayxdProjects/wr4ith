package com.ghostclient.setting;

/**
 * A text setting edited in the GUI.
 */
public final class StringSetting extends Setting<String> {
	private final int maxLength;

	public StringSetting(String id, String name, String defaultValue, int maxLength) {
		super(id, name, defaultValue == null ? "" : defaultValue);
		this.maxLength = Math.max(1, maxLength);
	}

	public int getMaxLength() {
		return maxLength;
	}

	@Override
	public void set(String value) {
		String source = value == null ? "" : value;
		StringBuilder cleaned = new StringBuilder(source.length());
		for (int i = 0; i < source.length(); i++) {
			char c = source.charAt(i);
			if (c == '\n' || c == '\r' || c == '\t' || c == '\u00a7') {
				cleaned.append(' ');
			} else if (!Character.isISOControl(c)) {
				cleaned.append(c);
			}
			if (cleaned.length() >= maxLength) {
				break;
			}
		}
		super.set(cleaned.toString());
	}

	@Override
	public String displayValue() {
		return getValue();
	}
}
