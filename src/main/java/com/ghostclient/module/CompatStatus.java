package com.ghostclient.module;

/**
 * Server compatibility label shown for every module. A module is only TESTED after it
 * was run on a real server environment; untested modules are never advertised as tested.
 */
public enum CompatStatus {
	TESTED("Tested"),
	PARTIALLY_COMPATIBLE("Partially Compatible"),
	UNSUPPORTED("Unsupported"),
	UNTESTED("Untested");

	private final String displayName;

	CompatStatus(String displayName) {
		this.displayName = displayName;
	}

	public String getDisplayName() {
		return displayName;
	}
}
