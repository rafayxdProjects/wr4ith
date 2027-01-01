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
import net.minecraft.util.math.Vec3d;

/**
 * Adds a forward push when you leave the ground on a normal jump. It only changes your
 * own jump velocity and sends no extra packets. Servers may correct the extra distance.
 */
public final class LongJumpModule extends Module {
	private final NumberSetting boost = addSetting(
			new NumberSetting("boost", "Jump Boost", 0.65, 0.1, 2.0, 0.05));
	private final BoolSetting requireSprint = addSetting(
			new BoolSetting("require_sprint", "Require Sprinting", false));

	private boolean wasOnGround;
	private int cooldown;

	public LongJumpModule() {
		super("long_jump", "LongJump", "Adds a forward push to your normal jump.",
				Category.MOVEMENT, Keybind.NONE, CompatStatus.UNTESTED);
	}

	@Override
	protected void onEnabled() {
		reset();
	}

	@Override
	protected void onDisabled() {
		reset();
	}

	@Override
	public void onWorldChange(ClientWorld world) {
		reset();
	}

	private void reset() {
		wasOnGround = false;
		cooldown = 0;
	}

	@Override
	public void onTick(MinecraftClient client) {
		ClientPlayerEntity player = client.player;
		if (player == null || client.world == null) {
			return;
		}
		if (cooldown > 0) {
			cooldown--;
		}
		boolean onGround = player.isOnGround();
		boolean jumped = wasOnGround && !onGround && player.getVelocity().y > 0.0 && player.getVelocity().y <= 0.7;
		wasOnGround = onGround;
		if (!jumped || cooldown > 0 || client.currentScreen != null || !player.isAlive() || player.isSpectator()
				|| player.isTouchingWater() || player.isClimbing() || player.hasVehicle() || player.isGliding()) {
			return;
		}
		if (requireSprint.getValue() && !player.isSprinting()) {
			return;
		}
		double yaw = Math.toRadians(player.getYaw());
		double fx = -Math.sin(yaw);
		double fz = Math.cos(yaw);
		Vec3d velocity = player.getVelocity();
		double vx = velocity.x + fx * boost.getValue();
		double vz = velocity.z + fz * boost.getValue();
		double horizontal = Math.sqrt(vx * vx + vz * vz);
		if (horizontal > 1.8) {
			double scale = 1.8 / horizontal;
			vx *= scale;
			vz *= scale;
		}
		player.setVelocity(vx, velocity.y, vz);
		cooldown = 5;
	}
}
