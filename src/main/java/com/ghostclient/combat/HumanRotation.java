package com.ghostclient.combat;

import java.util.Random;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

/**
 * Human-like view movement shared by Kill Aura and Triggerbot.
 *
 * The helper does not turn the view in one step. It waits a short reaction time when a
 * new target appears, turns with a fast part first and a slow part near the target, adds
 * a small overshoot that settles back, adds small camera noise, sometimes pauses for a
 * few ticks, and rounds each turn to the mouse sensitivity step grid.
 *
 * It only changes the local view rotation. It does not attack and sends no packets.
 */
public final class HumanRotation {
	private static final double NS_PER_TICK = 50_000_000.0;
	private static final float AIM_DOT = 0.99F;

	private final Random random = new Random();
	private int targetId = -1;
	private long reactionUntilNanos;
	private long lastTickNanos;
	private long pauseUntilNanos;
	private long lastTargetSeenNanos;
	private float overshootYaw;
	private float overshootPitch;
	private double noisePhase;
	private boolean hadTarget;

	/** Forgets the current target, reaction timer and all motion state. */
	public void reset() {
		targetId = -1;
		reactionUntilNanos = 0L;
		lastTickNanos = 0L;
		pauseUntilNanos = 0L;
		lastTargetSeenNanos = 0L;
		overshootYaw = 0.0F;
		overshootPitch = 0.0F;
		noisePhase = 0.0;
		hadTarget = false;
	}

	/** Keeps the motion state for a moment when no target is visible. */
	public void clearTarget() {
		hadTarget = false;
		targetId = -1;
		overshootYaw = 0.0F;
		overshootPitch = 0.0F;
	}

	/**
	 * Turns the view toward the target for one tick.
	 *
	 * @param speed setting from 1 to 10. Higher values turn faster.
	 * @param reactionMs extra wait in milliseconds when a new target appears.
	 * @param jitterDeg small camera noise in degrees. 0 turns the noise off.
	 * @return true when the view is close enough to the target to attack.
	 */
	public boolean aim(MinecraftClient client, ClientPlayerEntity player, LivingEntity target,
			float speed, float reactionMs, float jitterDeg) {
		if (client == null || player == null || target == null) {
			return false;
		}
		long now = System.nanoTime();
		double dt = lastTickNanos == 0L ? 1.0 : MathHelper.clamp((now - lastTickNanos) / NS_PER_TICK, 0.5, 2.0);
		lastTickNanos = now;
		lastTargetSeenNanos = now;

		Vec3d eye = player.getEyePos();
		Vec3d point = target.getEyePos();
		double dx = point.x - eye.x;
		double dy = point.y - eye.y;
		double dz = point.z - eye.z;
		double horizontal = Math.sqrt(dx * dx + dz * dz);
		float targetYaw = (float) (Math.toDegrees(Math.atan2(dz, dx)) - 90.0);
		float targetPitch = (float) (-Math.toDegrees(Math.atan2(dy, horizontal)));

		if (targetId != target.getId()) {
			targetId = target.getId();
			hadTarget = true;
			float wait = Math.max(0.0F, reactionMs) + random.nextFloat() * 45.0F;
			reactionUntilNanos = now + (long) (wait * 1_000_000.0);
			pauseUntilNanos = 0L;
			float yawDelta = MathHelper.wrapDegrees(targetYaw - player.getYaw());
			float pitchDelta = targetPitch - player.getPitch();
			// A new target gets a small human overshoot that settles back over a few ticks.
			overshootYaw = MathHelper.clamp(yawDelta * (random.nextFloat() * 0.06F + 0.03F), -7.0F, 7.0F);
			overshootPitch = MathHelper.clamp(pitchDelta * (random.nextFloat() * 0.06F + 0.03F), -4.0F, 4.0F);
		}

		if (now < reactionUntilNanos) {
			return false;
		}

		// Small random pauses while turning look like a hand that stops for a moment.
		if (now < pauseUntilNanos) {
			return isAimed(player, target, AIM_DOT);
		}
		if (jitterDeg > 0.0F && random.nextDouble() < 0.018) {
			pauseUntilNanos = now + (long) ((55.0F + random.nextFloat() * 80.0F) * 1_000_000.0);
			return isAimed(player, target, AIM_DOT);
		}

		float aimYaw = targetYaw + overshootYaw;
		float aimPitch = MathHelper.clamp(targetPitch + overshootPitch, -90.0F, 90.0F);
		float yawDelta = MathHelper.wrapDegrees(aimYaw - player.getYaw());
		float pitchDelta = aimPitch - player.getPitch();
		float distance = (float) Math.sqrt(yawDelta * yawDelta + pitchDelta * pitchDelta);
		if (distance < 0.05F) {
			overshootYaw *= 0.6F;
			overshootPitch *= 0.6F;
			return isAimed(player, target, AIM_DOT);
		}

		// Fast start, slow end. Large turns move faster than small corrections.
		float maxStep = (3.5F + MathHelper.clamp(speed, 1.0F, 10.0F) * 2.6F) * (float) dt;
		float ease = MathHelper.clamp(0.22F + distance / (maxStep * 6.5F), 0.22F, 1.0F);
		float step = Math.min(distance, maxStep * ease);

		noisePhase += dt * (0.21 + random.nextDouble() * 0.08);
		float jitterYaw = 0.0F;
		float jitterPitch = 0.0F;
		if (jitterDeg > 0.0F && distance > 0.8F) {
			jitterYaw = (float) (Math.sin(noisePhase * 1.7) * jitterDeg * 0.55 * dt);
			jitterPitch = (float) (Math.cos(noisePhase * 1.3) * jitterDeg * 0.35 * dt);
		}

		float unitYaw = yawDelta / distance;
		float unitPitch = pitchDelta / distance;
		float yawStep = unitYaw * step + jitterYaw;
		float pitchStep = unitPitch * step + jitterPitch;

		// Round the turn to the mouse sensitivity step grid, like a real mouse would.
		float gcd = mouseStepDegrees(client);
		yawStep = quantize(yawStep, gcd);
		pitchStep = quantize(pitchStep, gcd);
		yawStep = Math.max(-Math.abs(yawDelta), Math.min(Math.abs(yawDelta), yawStep)) * (yawDelta < 0 ? -1.0F : 1.0F);
		pitchStep = Math.max(-Math.abs(pitchDelta), Math.min(Math.abs(pitchDelta), pitchStep))
				* (pitchDelta < 0 ? -1.0F : 1.0F);

		player.setYaw(player.getYaw() + yawStep);
		player.setPitch(MathHelper.clamp(player.getPitch() + pitchStep, -90.0F, 90.0F));

		overshootYaw *= (float) Math.pow(0.74, dt);
		overshootPitch *= (float) Math.pow(0.74, dt);
		return isAimed(player, target, AIM_DOT);
	}

	/** Copies the turn from the source helper before it is reset, for the smooth mode. */
	public boolean isIdleFor(long ticks) {
		return !hadTarget || System.nanoTime() - lastTargetSeenNanos > ticks * 50_000_000L;
	}

	/** Mouse sensitivity step in degrees, based on the current game option. */
	public static float mouseStepDegrees(MinecraftClient client) {
		double sensitivity = 0.5;
		if (client != null && client.options != null && client.options.getMouseSensitivity() != null) {
			Double value = client.options.getMouseSensitivity().getValue();
			if (value != null) {
				sensitivity = MathHelper.clamp(value, 0.0, 1.0);
			}
		}
		double f = sensitivity * 0.6 + 0.2;
		return (float) Math.max(0.01, f * f * f * 1.2);
	}

	private static float quantize(float step, float grid) {
		if (step == 0.0F || grid <= 0.0F) {
			return step;
		}
		float rounded = Math.round(step / grid) * grid;
		if (rounded == 0.0F) {
			rounded = Math.signum(step) * grid;
		}
		return rounded;
	}

	/** True when the view direction is within a small cone of the target's eyes. */
	public static boolean isAimed(ClientPlayerEntity player, LivingEntity target, float minDot) {
		Vec3d eye = player.getEyePos();
		Vec3d point = target.getEyePos();
		double dx = point.x - eye.x;
		double dy = point.y - eye.y;
		double dz = point.z - eye.z;
		double length = Math.sqrt(dx * dx + dy * dy + dz * dz);
		if (length < 0.05) {
			return true;
		}
		double yaw = Math.toRadians(player.getYaw());
		double pitch = Math.toRadians(player.getPitch());
		double lookX = -Math.sin(yaw) * Math.cos(pitch);
		double lookY = -Math.sin(pitch);
		double lookZ = Math.cos(yaw) * Math.cos(pitch);
		double dot = (dx * lookX + dy * lookY + dz * lookZ) / length;
		return dot >= minDot;
	}
}
