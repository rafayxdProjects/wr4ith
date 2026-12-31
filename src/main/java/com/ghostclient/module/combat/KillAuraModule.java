package com.ghostclient.module.combat;

import com.ghostclient.GhostClient;
import com.ghostclient.combat.CombatManager;
import com.ghostclient.compat.CompatMonitor;
import com.ghostclient.keybind.Keybind;
import com.ghostclient.module.Category;
import com.ghostclient.module.Module;
import com.ghostclient.setting.BoolSetting;
import com.ghostclient.setting.ModeSetting;
import com.ghostclient.setting.NumberSetting;
import java.util.Locale;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.decoration.ArmorStandEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.Hand;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

/**
 * Attacks the nearest valid target in range. Intended for private testing worlds only.
 */
public final class KillAuraModule extends Module {
	private static final String ROTATION_NONE = "None";
	private static final String ROTATION_SNAP = "Snap";
	private static final String ROTATION_SMOOTH = "Smooth";

	private final NumberSetting range = addSetting(
			new NumberSetting("range", "Range", 3.0, 1.0, 6.0, 0.1));
	private final NumberSetting cps = addSetting(
			new NumberSetting("cps", "Attacks / sec", 10.0, 1.0, 20.0, 0.5));
	private final NumberSetting minCooldown = addSetting(
			new NumberSetting("cooldown", "Min Cooldown", 0.9, 0.5, 1.0, 0.05));
	private final ModeSetting rotation = addSetting(
			new ModeSetting("rotation", "Rotation", ROTATION_SMOOTH, ROTATION_NONE, ROTATION_SNAP, ROTATION_SMOOTH));
	private final NumberSetting rotationSpeed = addSetting(
			new NumberSetting("rot_speed", "Rotation Speed", 5.0, 1.0, 10.0, 0.5));
	private final BoolSetting playersOnly = addSetting(
			new BoolSetting("players_only", "Players Only", false));
	private final BoolSetting swing = addSetting(
			new BoolSetting("swing", "Swing Hand", true));

	private long nextAttackNanos;
	private LivingEntity target;

	public KillAuraModule() {
		super("kill_aura", "Kill Aura", "Attacks nearby targets. Use only in private testing worlds.", Category.COMBAT, Keybind.NONE);
	}

	@Override
	public void onWorldChange(ClientWorld world) {
		target = null;
		nextAttackNanos = 0L;
	}

	@Override
	protected void onEnabled() {
		nextAttackNanos = 0L;
	}

	@Override
	protected void onDisabled() {
		target = null;
		nextAttackNanos = 0L;
	}

	@Override
	public void onTick(MinecraftClient client) {
		ClientPlayerEntity player = client.player;
		ClientWorld world = client.world;
		if (player == null || world == null || client.interactionManager == null || client.currentScreen != null) {
			target = null;
			return;
		}
		if (!player.isAlive() || player.isSpectator()) {
			target = null;
			return;
		}

		target = findTarget(player, world);
		if (target == null) {
			return;
		}

		String rotationMode = rotation.getValue();
		if (!ROTATION_NONE.equals(rotationMode)) {
			applyRotation(player, target, ROTATION_SNAP.equals(rotationMode));
			if (!ROTATION_SNAP.equals(rotationMode) && !isAimed(player, target)) {
				return;
			}
		}

		long now = System.nanoTime();
		if (now < nextAttackNanos) {
			return;
		}
		if (player.getAttackCooldownProgress(0.0F) < minCooldown.getValue().floatValue()) {
			return;
		}
		if (!CombatHelper.canReachEntity(player, target)) {
			CompatMonitor.noteCombatFailure(getId(), String.format(Locale.ROOT,
					"attack skipped: target %.2f blocks away, entity reach %.2f",
					CombatHelper.entityReachDistance(player, target), CombatHelper.entityReach(player)));
			return;
		}

		CombatManager combat = GhostClient.get() == null ? null : GhostClient.get().getCombatManager();
		if (combat != null && !combat.tryClaimAction(getId())) {
			return;
		}
		client.interactionManager.attackEntity(player, target);
		if (swing.getValue()) {
			player.swingHand(Hand.MAIN_HAND);
		}
		nextAttackNanos = now + (long) (1_000_000_000.0 / cps.getValue());
	}

	private LivingEntity findTarget(ClientPlayerEntity player, ClientWorld world) {
		CombatManager combat = GhostClient.get() == null ? null : GhostClient.get().getCombatManager();
		LivingEntity candidate = combat != null
				? combat.getTargetFor(this, player, world, range.getValue(), playersOnly.getValue())
				: CombatHelper.findTarget(player, world, range.getValue(), playersOnly.getValue());
		if (candidate == null || CombatHelper.canReachEntity(player, candidate)) {
			return candidate;
		}
		// The shared or preferred target is outside real attack reach. Use a closer reachable
		// target this tick instead of skipping the attack, but keep the original candidate
		// so the skipped attack is still visible in diagnostics when nothing is reachable.
		LivingEntity fallback = CombatHelper.findReachableTarget(player, world, range.getValue(),
				playersOnly.getValue());
		return fallback != null ? fallback : candidate;
	}

	private void applyRotation(ClientPlayerEntity player, LivingEntity target, boolean snap) {
		Vec3d eye = player.getEyePos();
		Vec3d point = target.getEyePos();
		double dx = point.x - eye.x;
		double dy = point.y - eye.y;
		double dz = point.z - eye.z;
		double horizontal = Math.sqrt(dx * dx + dz * dz);
		float targetYaw = (float) (Math.toDegrees(Math.atan2(dz, dx)) - 90.0);
		float targetPitch = (float) (-Math.toDegrees(Math.atan2(dy, horizontal)));

		if (snap) {
			player.setYaw(targetYaw);
			player.setPitch(targetPitch);
			return;
		}

		float step = MathHelper.clamp(rotationSpeed.getValue().floatValue() * 0.1F, 0.05F, 1.0F);
		float yawDelta = MathHelper.wrapDegrees(targetYaw - player.getYaw());
		float pitchDelta = targetPitch - player.getPitch();
		player.setYaw(player.getYaw() + yawDelta * step);
		player.setPitch(MathHelper.clamp(player.getPitch() + pitchDelta * step, -90.0F, 90.0F));
	}

	private static boolean isAimed(ClientPlayerEntity player, LivingEntity target) {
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
		return dot >= 0.99;
	}
}
