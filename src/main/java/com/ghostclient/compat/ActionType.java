package com.ghostclient.compat;

/** Automated action kinds watched by the compatibility monitor. */
public enum ActionType {
	ATTACK("attack"),
	BLOCK_PLACE("block place"),
	BLOCK_BREAK("block break"),
	ITEM_USE("item use"),
	INVENTORY("inventory"),
	MOVEMENT_PACKET("movement packet");

	private final String displayName;

	ActionType(String displayName) {
		this.displayName = displayName;
	}

	public String getDisplayName() {
		return displayName;
	}
}
