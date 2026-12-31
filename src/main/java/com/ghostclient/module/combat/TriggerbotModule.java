package com.ghostclient.module.combat;

import com.ghostclient.GhostClient;
import com.ghostclient.combat.CombatManager;
import com.ghostclient.compat.CompatMonitor;
import com.ghostclient.keybind.Keybind;
import com.ghostclient.module.Category;
import com.ghostclient.module.Module;
import com.ghostclient.setting.BoolSetting;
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

public final class TriggerbotModule extends Module {
	private final NumberSetting minCooldown = addSetting(
			new NumberSetting("min_cooldown", "Min Cooldown", 0.95, 0.5, 1.0, 0.05));
	private final BoolSetting playersOnly = addSetting(
			new BoolSetting("players_only", "Players Only", false));
	private final BoolSetting onlyCrits = addSetting(
			new BoolSetting("only_crits", "Only Crits", false));
	private final BoolSetting swing = addSetting(
			new BoolSetting("swing", "Swing Hand", true));

	public TriggerbotModule() {
		super("triggerbot", "Triggerbot", "Attacks the entity under your crosshair.", Category.COMBAT, Keybind.NONE);
	}

	@Override
	public void onTick(MinecraftClient client) {
		ClientPlayerEntity player = client.player;
		ClientWorld world = client.world;
		if (player == null || world == null || client.interactionManager == null || client.currentScreen != null) {
			return;
		}
		if (!player.isAlive() || player.isSpectator()) {
			return;
		}
		if (!(client.crosshairTarget instanceof EntityHitResult hit)) {
			return;
		}

		Entity target = hit.getEntity();
		if (!(target instanceof LivingEntity living) || living == player || !living.isAlive() || living.isRemoved()
				|| living.isSpectator() || living instanceof ArmorStandEntity) {
			return;
		}
		if (playersOnly.getValue() && !(living instanceof PlayerEntity)) {
			return;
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
