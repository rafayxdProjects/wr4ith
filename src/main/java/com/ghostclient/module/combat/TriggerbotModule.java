package com.ghostclient.module.combat;

import com.ghostclient.GhostClient;
import com.ghostclient.combat.CombatManager;
import com.ghostclient.combat.HumanRotation;
import com.ghostclient.compat.CompatMonitor;
import com.ghostclient.keybind.Keybind;
import com.ghostclient.module.Category;
import com.ghostclient.module.Module;
import com.ghostclient.module.fun.FakePlayerModule;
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
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

/**
 * Attacks the entity under your crosshair. The default Human rotation turns the view
 * toward the hovered entity with a short reaction time, easing, small noise and a settled
 * aim before the attack, so the head motion looks like a hand on a mouse.
 */
public final class TriggerbotModule extends Module {
	private static final String ROTATION_NONE = "None";
	private static final String ROTATION_SMOOTH = "Smooth";
	private static final String ROTATION_HUMAN = "Human";

	private final NumberSetting minCooldown = addSetting(
			new NumberSetting("min_cooldown", "Min Cooldown", 0.95, 0.5, 1.0, 0.05));
	private final ModeSetting rotation = addSetting(
			new ModeSetting("rotation", "Rotation", ROTATION_HUMAN, ROTATION_NONE, ROTATION_SMOOTH, ROTATION_HUMAN));
	private final NumberSetting rotationSpeed = addSetting(
			new NumberSetting("rot_speed", "Rotation Speed", 5.0, 1.0, 10.0, 0.5));
	private final NumberSetting reaction = addSetting(
			new NumberSetting("reaction", "Reaction (ms)", 90.0, 0.0, 500.0, 10.0));
	private final NumberSetting jitter = addSetting(
			new NumberSetting("jitter", "Aim Jitter", 0.3, 0.0, 2.0, 0.05));
	private final BoolSetting playersOnly = addSetting(
			new BoolSetting("players_only", "Players Only", false));
	private final BoolSetting onlyCrits = addSetting(
			new BoolSetting("only_crits", "Only Crits", false));
	private final BoolSetting swing = addSetting(
			new BoolSetting("swing", "Swing Hand", true));

	private final HumanRotation humanRotation = new HumanRotation();
	private LivingEntity lastTarget;

	public TriggerbotModule() {
		super("triggerbot", "Triggerbot", "Attacks the entity under your crosshair.", Category.COMBAT, Keybind.NONE);
	}

	@Override
	public void onWorldChange(ClientWorld world) {
		lastTarget = null;
		humanRotation.reset();
	}

	@Override
	protected void onEnabled() {
		humanRotation.reset();
	}

	@Override
	protected void onDisabled() {
		lastTarget = null;
		humanRotation.reset();
	}

	@Override
	public void onTick(MinecraftClient client) {
		ClientPlayerEntity player = client.player;
		ClientWorld world = client.world;
		if (player == null || world == null || client.interactionManager == null || client.currentScreen != null) {
			lastTarget = null;
			humanRotation.clearTarget();
			return;
		}
		if (!player.isAlive() || player.isSpectator()) {
			lastTarget = null;
			humanRotation.clearTarget();
			return;
		}
		if (!(client.crosshairTarget instanceof EntityHitResult hit)) {
			lastTarget = null;
			humanRotation.clearTarget();
			return;
		}

		Entity target = hit.getEntity();
		if (!(target instanceof LivingEntity living) || living == player || !living.isAlive() || living.isRemoved()
				|| living.isSpectator() || living instanceof ArmorStandEntity) {
			lastTarget = null;
			humanRotation.clearTarget();
			return;
		}
		if (playersOnly.getValue() && !(living instanceof PlayerEntity)) {
			lastTarget = null;
			humanRotation.clearTarget();
			return;
		}
		if (FakePlayerModule.isFake(living)) {
			lastTarget = null;
			humanRotation.clearTarget();
			return;
		}
		if (lastTarget != living) {
			lastTarget = living;
			humanRotation.clearTarget();
		}

		String rotationMode = rotation.getValue();
		if (!ROTATION_NONE.equals(rotationMode)) {
			boolean aimed;
			if (ROTATION_HUMAN.equals(rotationMode)) {
				aimed = humanRotation.aim(client, player, living, rotationSpeed.getValue().floatValue(),
						reaction.getValue().floatValue(), jitter.getValue().floatValue());
			} else {
				applySmoothRotation(player, living);
				aimed = HumanRotation.isAimed(player, living, 0.99F);
			}
			if (!aimed) {
				return;
			}
		}

		if (player.getAttackCooldownProgress(0.0F) < minCooldown.getValue().floatValue()) {
			return;
		}
		if (onlyCrits.getValue() && !isCriticalHit(player)) {
			return;
		}
		if (!CombatHelper.canReachEntity(player, living)) {
			CompatMonitor.noteCombatFailure(getId(), String.format(Locale.ROOT,
					"attack skipped: target %.2f blocks away, entity reach %.2f",
					CombatHelper.entityReachDistance(player, living), CombatHelper.entityReach(player)));
			return;
		}

		CombatManager combat = GhostClient.get() == null ? null : GhostClient.get().getCombatManager();
		if (combat != null && !combat.tryClaimAction(getId())) {
			return;
		}
		client.interactionManager.attackEntity(player, living);
		if (swing.getValue()) {
			player.swingHand(Hand.MAIN_HAND);
		}
	}

	private void applySmoothRotation(ClientPlayerEntity player, LivingEntity target) {
		Vec3d eye = player.getEyePos();
		Vec3d point = target.getEyePos();
		double dx = point.x - eye.x;
		double dy = point.y - eye.y;
		double dz = point.z - eye.z;
		double horizontal = Math.sqrt(dx * dx + dz * dz);
		float targetYaw = (float) (Math.toDegrees(Math.atan2(dz, dx)) - 90.0);
		float targetPitch = (float) (-Math.toDegrees(Math.atan2(dy, horizontal)));
		float step = MathHelper.clamp(rotationSpeed.getValue().floatValue() * 0.1F, 0.05F, 1.0F);
		float yawDelta = MathHelper.wrapDegrees(targetYaw - player.getYaw());
		float pitchDelta = targetPitch - player.getPitch();
		player.setYaw(player.getYaw() + yawDelta * step);
		player.setPitch(MathHelper.clamp(player.getPitch() + pitchDelta * step, -90.0F, 90.0F));
	}

	private static boolean isCriticalHit(ClientPlayerEntity player) {
		return player.fallDistance > 0.0F
				&& !player.isOnGround()
				&& !player.isClimbing()
				&& !player.isTouchingWater()
				&& !player.hasStatusEffect(StatusEffects.BLINDNESS)
				&& !player.hasVehicle()
				&& !player.isGliding();
	}
}
