package com.ghostclient.module.movement;

import com.ghostclient.keybind.Keybind;
import com.ghostclient.module.Category;
import com.ghostclient.module.CompatStatus;
import com.ghostclient.module.Module;
import com.ghostclient.setting.NumberSetting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.world.ClientWorld;

/** Climbs up walls while you push into them and hold forward. */
public final class SpiderModule extends Module {
	private final NumberSetting climbSpeed = addSetting(
			new NumberSetting("climb_speed", "Climb Speed", 0.2, 0.1, 0.4, 0.02));

	public SpiderModule() {
		super("spider", "Spider", "Lets you climb up walls while pushing into them.",
				Category.MOVEMENT, Keybind.NONE, CompatStatus.UNTESTED);
	}

	@Override
	public void onTick(MinecraftClient client) {
		ClientPlayerEntity player = client.player;
		ClientWorld world = client.world;
		if (player == null || world == null || client.currentScreen != null) {
			return;
		}
		if (!player.isAlive() || player.isSpectator() || player.isTouchingWater() || player.isGliding()
				|| player.hasVehicle()) {
			return;
		}
		boolean forward = player.input != null && player.input.playerInput != null
				&& player.input.playerInput.forward();
		if (!forward || !player.horizontalCollision || player.isOnGround()) {
			return;
		}
		player.setVelocity(player.getVelocity().x, climbSpeed.getValue(), player.getVelocity().z);
	}
}
