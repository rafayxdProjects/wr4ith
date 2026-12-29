package com.ghostclient.widgets;

/** Visual style of the widget backgrounds. Applies to every widget at once. */
public enum WidgetStyle {
	GHOST("Ghost"),
	GLASS("Glass"),
	SOLID("Solid"),
	MINIMAL("Minimal");

	private final String displayName;

	WidgetStyle(String displayName) {
		this.displayName = displayName;
	}

	public String getDisplayName() {
		return displayName;
	}

	public WidgetStyle next(int direction) {
		WidgetStyle[] values = values();
		return values[Math.floorMod(ordinal() + direction, values.length)];
	}

	public static WidgetStyle fromName(String name) {
		if (name != null) {
			for (WidgetStyle style : values()) {
				if (style.displayName.equalsIgnoreCase(name) || style.name().equalsIgnoreCase(name)) {
					return style;
				}
			}
		}
		return GHOST;
	}
}
