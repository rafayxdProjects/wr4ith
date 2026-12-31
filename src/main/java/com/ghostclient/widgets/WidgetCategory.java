package com.ghostclient.widgets;

/** Library groups shown in the Widget Editor sidebar. */
public enum WidgetCategory {
	PLAYER("Player"),
	COMBAT("Combat"),
	MOVEMENT("Movement"),
	SYSTEM("System"),
	FUN("Fun");

	private final String displayName;

	WidgetCategory(String displayName) {
		this.displayName = displayName;
	}

	public String getDisplayName() {
		return displayName;
	}
}
