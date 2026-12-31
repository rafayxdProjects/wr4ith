package com.ghostclient.module;

public enum Category {
	COMBAT("Combat"),
	PLAYER("Player"),
	RENDER("Render"),
	MISC("Misc"),
	ANARCHY("Anarchy"),
	FUN("Fun");

	private final String displayName;

	Category(String displayName) {
		this.displayName = displayName;
	}

	public String getDisplayName() {
		return displayName;
	}
}
