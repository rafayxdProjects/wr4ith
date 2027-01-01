package com.ghostclient.module.movement;

import com.ghostclient.keybind.Keybind;
import com.ghostclient.module.Category;
import com.ghostclient.module.CompatStatus;
import com.ghostclient.module.Module;
import com.ghostclient.setting.BoolSetting;
import com.ghostclient.setting.NumberSetting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.world.ClientWorld;

/**
 * Caps your ground movement speed at a higher value while you move forward. It only
 * changes your own normal movement; it sends no extra movement packets.
 */
public final class SpeedModule extends Module {
	private final NumberSetting maxSpeed = addSetting(
			new NumberSetting("max_speed", "Max Speed", 0.40, 0.25, 0.80, 0.01));
	private final BoolSetting requireSprint = addSetting(
			new BoolSetting("require_sprint", "Require Sprinting", true));

	public SpeedModule() {
		super("speed", "Speed", "Increases your ground movement speed while moving forward.",
				Category.MOVEMENT, Keybind.NONE, CompatStatus.UNTESTED);
	}

	@Override
	public void onTick(MinecraftClient client) {
		ClientPlayerEntity player = client.player;
		ClientWorld world = client.world;
		if (player == null || world == null || client.currentScreen != null) {
			return;
		}
		if (!player.isAlive() || player.isSpectator() || !player.isOnGround() || player.isSneaking()
				|| player.isUsingItem() || player.isTouchingWater() || player.hasVehicle() || player.isGliding()) {
			return;
		}
		if (requireSprint.getValue() && !player.isSprinting()) {
			return;
		}
		boolean forward = player.input != null && player.input.playerInput != null
				&& player.input.playerInput.forward();
		if (!forward) {
			return;
		}
		double vx = player.getVelocity().x;
		double vz = player.getVelocity().z;
		double current = Math.sqrt(vx * vx + vz * vz);
		double target = maxSpeed.getValue();
		if (current < 0.02 || current >= target) {
			return;
		}
		double scale = target / current;
		player.setVelocity(vx * scale, player.getVelocity().y, vz * scale);
	}
}
