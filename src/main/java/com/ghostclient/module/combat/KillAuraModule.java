package com.ghostclient.module.combat;

import com.ghostclient.GhostClient;
import com.ghostclient.combat.CombatManager;
import com.ghostclient.combat.HumanRotation;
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
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.Hand;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

/**
 * Attacks the nearest valid target in range. Intended for private testing worlds only.
 * The default Human rotation waits, eases, adds small noise and settles like a hand on
 * a mouse. Snap and Smooth stay available for existing configs.
 */
public final class KillAuraModule extends Module {
	private static final String ROTATION_NONE = "None";
	private static final String ROTATION_SNAP = "Snap";
	private static final String ROTATION_SMOOTH = "Smooth";
	private static final String ROTATION_HUMAN = "Human";

	private final NumberSetting range = addSetting(
			new NumberSetting("range", "Range", 3.0, 1.0, 6.0, 0.1));
	private final NumberSetting cps = addSetting(
			new NumberSetting("cps", "Attacks / sec", 10.0, 1.0, 20.0, 0.5));
	private final NumberSetting minCooldown = addSetting(
			new NumberSetting("cooldown", "Min Cooldown", 0.9, 0.5, 1.0, 0.05));
	private final ModeSetting rotation = addSetting(
			new ModeSetting("rotation", "Rotation", ROTATION_HUMAN, ROTATION_NONE, ROTATION_SNAP, ROTATION_SMOOTH,
					ROTATION_HUMAN));
	private final NumberSetting rotationSpeed = addSetting(
			new NumberSetting("rot_speed", "Rotation Speed", 5.0, 1.0, 10.0, 0.5));
	private final NumberSetting reaction = addSetting(
			new NumberSetting("reaction", "Reaction (ms)", 110.0, 0.0, 500.0, 10.0));
	private final NumberSetting jitter = addSetting(
			new NumberSetting("jitter", "Aim Jitter", 0.35, 0.0, 2.0, 0.05));
	private final BoolSetting playersOnly = addSetting(
			new BoolSetting("players_only", "Players Only", false));
	private final BoolSetting swing = addSetting(
			new BoolSetting("swing", "Swing Hand", true));

	private final HumanRotation humanRotation = new HumanRotation();
	private long nextAttackNanos;
	private LivingEntity target;

	public KillAuraModule() {
		super("kill_aura", "Kill Aura", "Attacks nearby targets. Use only in private testing worlds.", Category.COMBAT, Keybind.NONE);
	}

	@Override
	public void onWorldChange(ClientWorld world) {
		target = null;
		nextAttackNanos = 0L;
		humanRotation.reset();
	}

	@Override
	protected void onEnabled() {
		nextAttackNanos = 0L;
		humanRotation.reset();
	}

	@Override
	protected void onDisabled() {
		target = null;
		nextAttackNanos = 0L;
		humanRotation.reset();
	}

	@Override
	public void onTick(MinecraftClient client) {
		ClientPlayerEntity player = client.player;
		ClientWorld world = client.world;
		if (player == null || world == null || client.interactionManager == null || client.currentScreen != null) {
			target = null;
			humanRotation.clearTarget();
			return;
		}
		if (!player.isAlive() || player.isSpectator()) {
			target = null;
			humanRotation.clearTarget();
			return;
		}

		target = findTarget(player, world);
		if (target == null) {
			humanRotation.clearTarget();
			return;
		}

		String rotationMode = rotation.getValue();
		if (!ROTATION_NONE.equals(rotationMode)) {
			boolean aimed;
			if (ROTATION_HUMAN.equals(rotationMode)) {
				aimed = humanRotation.aim(client, player, target, rotationSpeed.getValue().floatValue(),
						reaction.getValue().floatValue(), jitter.getValue().floatValue());
			} else {
				applyRotation(player, target, ROTATION_SNAP.equals(rotationMode));
				aimed = ROTATION_SNAP.equals(rotationMode) || isAimed(player, target);
			}
			if (!aimed) {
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
		return HumanRotation.isAimed(player, target, 0.99F);
	}
}
