package com.ghostclient.module.combat;

import com.ghostclient.keybind.Keybind;
import com.ghostclient.module.Category;
import com.ghostclient.module.CompatStatus;
import com.ghostclient.module.Module;
import com.ghostclient.module.fun.FakePlayerModule;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.Hand;

/**
 * Turns a normal ground attack into a falling critical hit. The first attack is held
 * back, the player jumps once, and the attack is sent again while falling. This uses
 * the normal jump and attack path and sends no extra packets.
 */
public final class CriticalsModule extends Module {
	private LivingEntity pending;
	private int pendingTicks;
	private boolean jumped;
	private boolean releasing;

	public CriticalsModule() {
		super("criticals", "Criticals", "Turns your attacks into critical hits by jumping first.",
				Category.COMBAT, Keybind.NONE, CompatStatus.UNTESTED);
	}

	@Override
	protected void onEnabled() {
		clear();
	}

	@Override
	protected void onDisabled() {
		clear();
	}

	@Override
	public void onWorldChange(ClientWorld world) {
		clear();
	}

	private void clear() {
		pending = null;
		pendingTicks = 0;
		jumped = false;
	}

	/**
	 * Called by the attack hook before an attack is sent. Returns true when this attack
	 * must be held back so it can be sent again during the fall.
	 */
	public boolean delayAttack(PlayerEntity attacker, net.minecraft.entity.Entity target) {
		if (!isEnabled() || releasing || !(attacker instanceof ClientPlayerEntity player)
				|| !(target instanceof LivingEntity living)) {
			return false;
		}
		if (living == player || !living.isAlive() || living.isRemoved() || living.isSpectator()
				|| FakePlayerModule.isFake(living)) {
			return false;
		}
		MinecraftClient client = MinecraftClient.getInstance();
		if (client == null || client.player != player || client.currentScreen != null || client.interactionManager == null) {
			return false;
		}
		if (!player.isAlive() || player.isSpectator() || !CombatHelper.canReachEntity(player, living)) {
			return false;
		}
		if (isCriticalHit(player)) {
			return false;
		}
		if (player.isTouchingWater() || player.isClimbing() || player.hasVehicle() || player.isGliding()
				|| player.hasStatusEffect(StatusEffects.BLINDNESS)) {
			return false;
		}
		if (pending != null && pending.isAlive() && !pending.isRemoved()) {
			return true;
		}
		pending = living;
		pendingTicks = 0;
		jumped = false;
		return true;
	}

	@Override
	public void onTick(MinecraftClient client) {
		if (pending == null) {
			return;
		}
		ClientPlayerEntity player = client.player;
		if (player == null || client.world == null || client.interactionManager == null || client.currentScreen != null
				|| !player.isAlive() || player.isSpectator() || !pending.isAlive() || pending.isRemoved()
				|| player.isTouchingWater() || player.isClimbing() || player.hasVehicle() || player.isGliding()
				|| !CombatHelper.canReachEntity(player, pending)) {
			clear();
			return;
		}
		if (++pendingTicks > 30) {
			clear();
			return;
		}
		if (player.isOnGround() && !jumped) {
			player.jump();
			jumped = true;
			return;
		}
		if (!player.isOnGround() && isCriticalHit(player)) {
			releasing = true;
			try {
				client.interactionManager.attackEntity(player, pending);
				player.swingHand(Hand.MAIN_HAND);
			} finally {
				releasing = false;
			}
			clear();
			return;
		}
		// The jump was blocked or the fall ended without a critical window. Drop the held attack.
		if (jumped && player.isOnGround() && pendingTicks > 3) {
			clear();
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
