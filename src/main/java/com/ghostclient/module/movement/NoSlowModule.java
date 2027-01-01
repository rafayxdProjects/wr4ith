package com.ghostclient.module.movement;

import com.ghostclient.keybind.Keybind;
import com.ghostclient.module.Category;
import com.ghostclient.module.CompatStatus;
import com.ghostclient.module.Module;
import com.ghostclient.setting.NumberSetting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.math.Vec3d;

/**
 * Removes the walking slowdown while you use an item (food, shield, bow). It raises your
 * own ground velocity back toward normal walking speed. It does not change item use and
 * sends no extra packets. Servers may correct the extra speed.
 */
public final class NoSlowModule extends Module {
	private static final double WALK_SPEED = 0.13;

	private final NumberSetting compensation = addSetting(
			new NumberSetting("compensation", "Compensation %", 100.0, 0.0, 100.0, 5.0));

	public NoSlowModule() {
		super("no_slow", "NoSlow", "Removes the walking slowdown while using an item.",
				Category.MOVEMENT, Keybind.NONE, CompatStatus.UNTESTED);
	}

	@Override
	public void onTick(MinecraftClient client) {
		ClientPlayerEntity player = client.player;
		ClientWorld world = client.world;
		if (player == null || world == null || client.currentScreen != null) {
			return;
		}
		if (!player.isAlive() || player.isSpectator() || !player.isUsingItem() || player.isSneaking()
				|| !player.isOnGround() || player.isTouchingWater() || player.hasVehicle() || player.isGliding()) {
			return;
		}
		if (player.input == null || player.input.playerInput == null || !player.input.playerInput.forward()) {
			return;
		}
		Vec3d velocity = player.getVelocity();
		double current = Math.sqrt(velocity.x * velocity.x + velocity.z * velocity.z);
		if (current < 0.015 || current >= WALK_SPEED) {
			return;
		}
		double target = current + (WALK_SPEED - current) * (compensation.getValue() / 100.0);
		double scale = target / current;
		player.setVelocity(velocity.x * scale, velocity.y, velocity.z * scale);
	}
}
