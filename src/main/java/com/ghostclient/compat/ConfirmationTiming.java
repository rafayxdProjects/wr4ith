package com.ghostclient.compat;

/**
 * Pure timing helper for server confirmation checks. A fixed delay gives false
 * "unconfirmed" events on a high-latency connection, so the delay grows with the
 * player's reported latency. It never shortens the base delay and never exceeds a
 * small cap, so stale checks are still released quickly.
 */
public final class ConfirmationTiming {
	public static final int BASE_DELAY_TICKS = 8;
	public static final int MAX_DELAY_TICKS = 40;
	private static final int MILLIS_PER_TICK = 50;
	private static final int MAX_LATENCY_MS = 2_000;

	private ConfirmationTiming() {
	}

	/** Returns the tick delay for a confirmation check for the given latency in ms. */
	public static int delayTicks(int latencyMs) {
		int clamped = Math.max(0, Math.min(MAX_LATENCY_MS, latencyMs));
		int extra = (clamped + MILLIS_PER_TICK - 1) / MILLIS_PER_TICK;
		return Math.min(MAX_DELAY_TICKS, BASE_DELAY_TICKS + extra);
	}
}
