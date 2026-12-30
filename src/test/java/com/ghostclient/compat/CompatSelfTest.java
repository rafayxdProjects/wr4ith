package com.ghostclient.compat;

/**
 * Small self-test for the pure compatibility rules. It runs without Minecraft, so it
 * checks profile limits, counters, event bounds and fail-safe thresholds only. It does not
 * test real packet handling or any anti-cheat server.
 */
public final class CompatSelfTest {
	private static int passed;

	private CompatSelfTest() {
	}

	public static void main(String[] args) {
		profileNamesAndCycling();
		movementPacketsAndBlockedDedup();
		actionRateLimitAndReach();
		inventoryInterval();
		manualActionsAreIgnored();
		recentActionAndCorrections();
		unconfirmedAndFailSafe();
		eventsAreBounded();
		perProfileStatsAreIndependent();
		System.out.println("CompatSelfTest: " + passed + " checks passed.");
	}

	private static void profileNamesAndCycling() {
		check(AcProfile.fromName("grimac") == AcProfile.GRIM, "GrimAC name");
		check(AcProfile.fromName("Vulcan") == AcProfile.VULCAN, "Vulcan name");
		check(AcProfile.fromName("SPARTAN") == AcProfile.SPARTAN, "Spartan enum name");
		check(AcProfile.fromName("unknown") == AcProfile.OFF, "unknown falls back to Off");
		check(AcProfile.fromName(null) == AcProfile.OFF, "null falls back to Off");
		check(AcProfile.OFF.next(1) == AcProfile.GRIM, "next from Off");
		check(AcProfile.GRIM.next(-1) == AcProfile.OFF, "previous from GrimAC");
		check(AcProfile.OFF.next(-1) == AcProfile.SPARTAN, "previous wraps to Spartan");
		check(AcProfile.OFF.allowsMovementPackets(), "Off allows movement packets");
		check(!AcProfile.GRIM.allowsMovementPackets(), "GrimAC refuses movement packets");
		check(!AcProfile.VULCAN.allowsMovementPackets(), "Vulcan refuses movement packets");
		check(!AcProfile.SPARTAN.allowsMovementPackets(), "Spartan refuses movement packets");
	}

	private static void movementPacketsAndBlockedDedup() {
		CompatState state = new CompatState(AcProfile.OFF);
		long t = 2_000_000_000L;
		check(state.beginAction("no_fall", ActionType.MOVEMENT_PACKET, 0.0, t).allowed(),
				"Off allows NoFall packet");
		check(state.stats(AcProfile.OFF).actions() == 1L, "Off action counted");
		state.setProfile(AcProfile.GRIM);
		CompatState.Decision blocked = state.beginAction("no_fall", ActionType.MOVEMENT_PACKET, 0.0, t + 1_000_000_000L);
		check(!blocked.allowed(), "GrimAC blocks NoFall packet");
		check(blocked.reason() != null && blocked.reason().contains("movement packets"), "blocked reason is clear");
		check(state.stats(AcProfile.GRIM).blocked() == 1L, "first blocked event counted");
		state.beginAction("no_fall", ActionType.MOVEMENT_PACKET, 0.0, t + 1_100_000_000L);
		check(state.stats(AcProfile.GRIM).blocked() == 1L, "repeated block inside one second is deduplicated");
		state.beginAction("no_fall", ActionType.MOVEMENT_PACKET, 0.0, t + 2_100_000_000L);
		check(state.stats(AcProfile.GRIM).blocked() == 2L, "blocked event counted again after one second");
		check(state.stats(AcProfile.GRIM).actions() == 0L, "blocked action is not counted as an action");
	}

	private static void actionRateLimitAndReach() {
		CompatState state = new CompatState(AcProfile.GRIM);
		long t = 3_000_000_000L;
		check(state.beginAction("surround", ActionType.BLOCK_PLACE, 4.0, t).allowed(), "first placement allowed");
		check(!state.beginAction("surround", ActionType.BLOCK_PLACE, 4.0, t + 50_000_000L).allowed(),
				"placement inside 100 ms blocked");
		check(!state.beginAction("surround", ActionType.BLOCK_PLACE, 4.0, t + 99_000_000L).allowed(),
				"placement at 99 ms blocked");
		check(state.beginAction("surround", ActionType.BLOCK_PLACE, 4.0, t + 100_000_000L).allowed(),
				"placement at 100 ms allowed");
		CompatState reachState = new CompatState(AcProfile.VULCAN);
		CompatState.Decision tooFar = reachState.beginAction("against", ActionType.BLOCK_PLACE, 5.0, t);
		check(!tooFar.allowed() && tooFar.reason().contains("reach"), "reach above profile limit blocked");
		check(reachState.beginAction("against", ActionType.BLOCK_PLACE, 4.5, t).allowed(),
				"reach at profile limit allowed");
	}

	private static void inventoryInterval() {
		CompatState state = new CompatState(AcProfile.OFF);
		long t = 4_000_000_000L;
		check(state.beginAction("auto_totem", ActionType.INVENTORY, 0.0, t).allowed(), "Off inventory action allowed");
		check(!state.beginAction("auto_totem", ActionType.INVENTORY, 0.0, t + 59_000_000L).allowed(),
				"Off base inventory gap of 60 ms applies");
		check(state.beginAction("auto_totem", ActionType.INVENTORY, 0.0, t + 60_000_000L).allowed(),
				"Off inventory action allowed at 60 ms");

		CompatState grim = new CompatState(AcProfile.GRIM);
		long g = 5_000_000_000L;
		check(grim.beginAction("auto_armor", ActionType.INVENTORY, 0.0, g).allowed(), "GrimAC first inventory allowed");
		check(!grim.beginAction("auto_armor", ActionType.INVENTORY, 0.0, g + 79_000_000L).allowed(),
				"GrimAC inventory gap of 80 ms applies");
		check(grim.beginAction("auto_armor", ActionType.INVENTORY, 0.0, g + 80_000_000L).allowed(),
				"GrimAC inventory allowed at 80 ms");
	}

	private static void manualActionsAreIgnored() {
		CompatState state = new CompatState(AcProfile.SPARTAN);
		long t = 6_000_000_000L;
		check(state.beginAction(null, ActionType.ATTACK, 3.0, t).allowed(), "manual attack allowed");
		check(state.beginAction(null, ActionType.MOVEMENT_PACKET, 0.0, t).allowed(), "manual packet allowed");
		check(state.stats(AcProfile.SPARTAN).actions() == 0L, "manual actions not counted");
		check(state.stats(AcProfile.SPARTAN).blocked() == 0L, "manual actions never blocked");
	}

	private static void recentActionAndCorrections() {
		CompatState state = new CompatState(AcProfile.OFF);
		state.setProfile(AcProfile.GRIM);
		long t = 7_000_000_000L;
		check(state.beginAction("kill_aura", ActionType.ATTACK, 2.0, t).allowed(), "GrimAC attack allowed");
		check("kill_aura".equals(state.moduleForRecentAction(t + 1_000_000_000L)), "recent action attributed");
		check(state.moduleForRecentAction(t + 1_600_000_000L) == null, "old action not attributed");
		state.noteServerCorrection("kill_aura", "server position correction of 0.40 blocks");
		check(state.stats(AcProfile.GRIM).corrections() == 1L, "correction counted for active profile");
		check(state.stats(AcProfile.OFF).corrections() == 0L, "correction not counted for other profile");
	}

	private static void unconfirmedAndFailSafe() {
		CompatState state = new CompatState(AcProfile.GRIM);
		check(state.noteUnconfirmed("surround", "block placement not confirmed") == 1, "first unconfirmed");
		check(!state.shouldFailSafe("surround"), "one unconfirmed does not fail safe");
		state.noteConfirmed("surround");
		check(state.unconfirmedCount("surround") == 0, "confirmed action resets count");
		state.noteUnconfirmed("surround", "not confirmed");
		state.noteUnconfirmed("surround", "not confirmed");
		check(!state.shouldFailSafe("surround"), "two unconfirmed does not fail safe");
		state.noteUnconfirmed("surround", "not confirmed");
		check(state.shouldFailSafe("surround"), "GrimAC fail-safe after three unconfirmed");
		state.noteFailSafe("surround", "three unconfirmed; module disabled");
		check(state.unconfirmedCount("surround") == 0, "fail-safe clears unconfirmed count");
		check(!state.shouldFailSafe("surround"), "count is zero after fail-safe");
		check("failsafe".equals(state.events().get(state.events().size() - 1).type()), "fail-safe event logged");

		CompatState off = new CompatState(AcProfile.OFF);
		for (int i = 0; i < 10; i++) {
			off.noteUnconfirmed("surround", "not confirmed");
		}
		check(!off.shouldFailSafe("surround"), "Off never disables automatically");
	}

	private static void eventsAreBounded() {
		CompatState state = new CompatState(AcProfile.OFF);
		for (int i = 0; i < 300; i++) {
			state.noteServerCorrection(null, "test " + i);
		}
		check(state.events().size() == 250, "event list is bounded to 250");
		check(state.events().get(249).detail().equals("test 299"), "newest event is kept");
	}

	private static void perProfileStatsAreIndependent() {
		CompatState state = new CompatState(AcProfile.OFF);
		long t = 8_000_000_000L;
		state.beginAction("surround", ActionType.BLOCK_PLACE, 3.0, t);
		state.setProfile(AcProfile.VULCAN);
		state.beginAction("surround", ActionType.BLOCK_PLACE, 3.0, t + 1_000_000_000L);
		check(state.stats(AcProfile.OFF).actions() == 1L, "Off stats stay separate");
		check(state.stats(AcProfile.VULCAN).actions() == 1L, "Vulcan stats counted separately");
		check(state.stats(AcProfile.GRIM).actions() == 0L, "untested profile starts at zero");
	}

	private static void check(boolean condition, String name) {
		if (!condition) {
			throw new AssertionError("FAILED: " + name);
		}
		passed++;
	}
}
