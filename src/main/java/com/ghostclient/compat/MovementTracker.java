package com.ghostclient.compat;

import java.util.Locale;

/**
 * Pure movement observation state. It never changes position, rotation or packets.
 *
 * It tracks the client ground state, counts server corrections and records a prediction
 * discrepancy when a server position correction differs from the client position by more
 * than a small threshold (or a rotation correction differs by more than a few degrees).
 * The server position is the authoritative state; a correction reconciles the tracker to
 * that state. This is diagnostic only and adds no evasion logic.
 */
public final class MovementTracker {
	public static final double CORRECTION_THRESHOLD = 0.05;
	public static final double PREDICTION_DISTANCE_THRESHOLD = 0.25;
	public static final double PREDICTION_ROTATION_THRESHOLD = 10.0;

	public record Correction(double distance, double rotationDegrees, int latencyMs, boolean predictionDiscrepancy) {
	}

	public record Snapshot(boolean tracking, boolean onGround, long ticks, long groundChanges, long corrections,
			long predictionDiscrepancies, double lastCorrectionDistance, long ticksSinceCorrection, double x, double y,
			double z, int latencyMs) {
	}

	private boolean tracking;
	private boolean onGround;
	private long tick;
	private long groundChanges;
	private long corrections;
	private long predictionDiscrepancies;
	private double lastCorrectionDistance;
	private long lastCorrectionTick = -1L;
	private double x;
	private double y;
	private double z;
	private int latencyMs;

	/** Clears everything for a new diagnostics session. */
	public void reset() {
		tracking = false;
		onGround = false;
		tick = 0L;
		groundChanges = 0L;
		corrections = 0L;
		predictionDiscrepancies = 0L;
		lastCorrectionDistance = 0.0;
		lastCorrectionTick = -1L;
		x = 0.0;
		y = 0.0;
		z = 0.0;
		latencyMs = 0;
	}

	/** Clears the tick anchor after a world change or disconnect; session counters stay. */
	public void onWorldChange() {
		tracking = false;
		lastCorrectionTick = -1L;
	}

	/** Called once per client tick while a player exists. */
	public void onClientTick(long tick, double x, double y, double z, boolean onGround, int latencyMs) {
		this.tick = tick;
		this.x = x;
		this.y = y;
		this.z = z;
		this.latencyMs = Math.max(0, latencyMs);
		if (!tracking) {
			tracking = true;
			this.onGround = onGround;
			return;
		}
		if (this.onGround != onGround) {
			groundChanges++;
			this.onGround = onGround;
		}
	}

	/** Records a server position correction and reconciles the tracker to the server state. */
	public Correction onServerPositionCorrection(long tick, double dx, double dy, double dz, double rotationDegrees,
			int latencyMs) {
		double distance = Math.sqrt(dx * dx + dy * dy + dz * dz);
		double rotation = Math.abs(rotationDegrees);
		this.latencyMs = Math.max(0, latencyMs);
		boolean positionCorrection = distance >= CORRECTION_THRESHOLD;
		if (positionCorrection || rotation > 0.0) {
			corrections++;
			lastCorrectionTick = tick;
			// Reconcile the stored client anchor to the server-authoritative target.
			x += dx;
			y += dy;
			z += dz;
		}
		if (positionCorrection) {
			lastCorrectionDistance = distance;
		}
		boolean discrepancy = (positionCorrection && distance > PREDICTION_DISTANCE_THRESHOLD)
				|| rotation > PREDICTION_ROTATION_THRESHOLD;
		if (discrepancy) {
			predictionDiscrepancies++;
		}
		return new Correction(distance, rotation, this.latencyMs, discrepancy);
	}

	/** Records a server rotation-only correction. */
	public Correction onServerRotationCorrection(long tick, double rotationDegrees, int latencyMs) {
		double rotation = Math.abs(rotationDegrees);
		this.latencyMs = Math.max(0, latencyMs);
		if (rotation > 0.0) {
			corrections++;
			lastCorrectionTick = tick;
		}
		boolean discrepancy = rotation > PREDICTION_ROTATION_THRESHOLD;
		if (discrepancy) {
			predictionDiscrepancies++;
		}
		return new Correction(0.0, rotation, this.latencyMs, discrepancy);
	}

	public void onDisconnect() {
		tracking = false;
	}

	public Snapshot snapshot() {
		long since = lastCorrectionTick < 0L || tick < lastCorrectionTick ? 0L : tick - lastCorrectionTick;
		return new Snapshot(tracking, onGround, tick, groundChanges, corrections, predictionDiscrepancies,
				lastCorrectionDistance, since, x, y, z, latencyMs);
	}

	public String describe() {
		Snapshot s = snapshot();
		return String.format(Locale.ROOT,
				"tracking=%s ground=%s groundChanges=%d corrections=%d predictionDiscrepancies=%d lastCorrection=%.2f ticksSinceCorrection=%d latency=%dms pos=(%.2f,%.2f,%.2f)",
				s.tracking(), s.onGround(), s.groundChanges(), s.corrections(), s.predictionDiscrepancies(),
				s.lastCorrectionDistance(), s.ticksSinceCorrection(), s.latencyMs(), s.x(), s.y(), s.z());
	}
}
