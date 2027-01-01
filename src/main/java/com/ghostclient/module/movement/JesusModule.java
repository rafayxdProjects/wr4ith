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
 * Pushes you up near the water surface so you can move across water instead of sinking.
 * It only changes your own velocity and sends no extra packets. Servers with movement
 * checks can correct it. Sneak to swim normally.
 */
public final class JesusModule extends Module {
	private final NumberSetting lift = addSetting(
			new NumberSetting("lift", "Surface Lift", 0.10, 0.02, 0.30, 0.02));
	private final BoolSetting movingOnly = addSetting(
			new BoolSetting("moving_only", "Only When Moving", true));

	public JesusModule() {
		super("jesus", "Jesus", "Lets you move across the water surface.",
				Category.MOVEMENT, Keybind.NONE, CompatStatus.UNTESTED);
	}

	@Override
	public void onTick(MinecraftClient client) {
		ClientPlayerEntity player = client.player;
		ClientWorld world = client.world;
		if (player == null || world == null || client.currentScreen != null) {
			return;
		}
		if (!player.isAlive() || player.isSpectator() || !player.isTouchingWater() || player.isSneaking()
				|| player.hasVehicle() || player.isGliding()) {
			return;
		}
		if (movingOnly.getValue()) {
			if (player.input == null || player.input.playerInput == null) {
				return;
			}
			boolean moving = player.input.playerInput.forward() || player.input.playerInput.backward()
					|| player.input.playerInput.left() || player.input.playerInput.right();
			if (!moving) {
				return;
			}
		}
		Vec3d velocity = player.getVelocity();
		if (velocity.y < lift.getValue()) {
			player.setVelocity(velocity.x, lift.getValue(), velocity.z);
		}
		player.fallDistance = 0.0F;
	}
}
