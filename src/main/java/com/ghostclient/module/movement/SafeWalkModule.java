package com.ghostclient.module.movement;

import com.ghostclient.keybind.Keybind;
import com.ghostclient.module.Category;
import com.ghostclient.module.CompatStatus;
import com.ghostclient.module.Module;
import com.ghostclient.setting.NumberSetting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.math.BlockPos;

/**
 * Sneaks near ledges so you do not walk off an edge. It only sets the local sneaking
 * state and restores it when the ground ahead is safe again.
 */
public final class SafeWalkModule extends Module {
	private final NumberSetting lookAhead = addSetting(
			new NumberSetting("look_ahead", "Look Ahead", 0.45, 0.2, 1.0, 0.05));

	private boolean forcingSneak;

	public SafeWalkModule() {
		super("safe_walk", "SafeWalk", "Stops you from walking off ledges by sneaking near edges.",
				Category.MOVEMENT, Keybind.NONE, CompatStatus.UNTESTED);
	}

	@Override
	protected void onDisabled() {
		releaseSneak(null);
	}

	@Override
	public void onWorldChange(ClientWorld world) {
		forcingSneak = false;
	}

	@Override
	public void onTick(MinecraftClient client) {
		ClientPlayerEntity player = client.player;
		ClientWorld world = client.world;
		if (player == null || world == null) {
			releaseSneak(null);
			return;
		}
		if (!player.isAlive() || player.isSpectator() || player.hasVehicle()) {
			releaseSneak(player);
			return;
		}
		boolean userSneak = client.options.sneakKey.isPressed();
		if (forcingSneak) {
			if (userSneak) {
				// The player is holding sneak now; we no longer need to force it.
				forcingSneak = false;
			} else {
				forcingSneak = false;
				player.setSneaking(false);
			}
		}
		if (!player.isOnGround() || player.isSneaking()) {
			return;
		}
		double vx = player.getVelocity().x;
		double vz = player.getVelocity().z;
		double speed = Math.sqrt(vx * vx + vz * vz);
		if (speed < 0.01) {
			return;
		}
		double distance = lookAhead.getValue();
		double nx = player.getX() + vx / speed * distance;
		double nz = player.getZ() + vz / speed * distance;
		BlockPos below = BlockPos.ofFloored(nx, player.getY() - 0.5, nz);
		if (world.getBlockState(below).getCollisionShape(world, below).isEmpty()) {
			player.setSneaking(true);
			forcingSneak = true;
		}
	}

	private void releaseSneak(ClientPlayerEntity player) {
		if (forcingSneak && player != null && !player.isSneaking()) {
			player.setSneaking(false);
		}
		forcingSneak = false;
	}
}
