package com.ghostclient.module.movement;

import com.ghostclient.keybind.Keybind;
import com.ghostclient.module.Category;
import com.ghostclient.module.CompatStatus;
import com.ghostclient.module.Module;
import com.ghostclient.setting.NumberSetting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.world.ClientWorld;

/** Gives your normal jump a stronger upward push when you press jump on the ground. */
public final class HighJumpModule extends Module {
	private final NumberSetting strength = addSetting(
			new NumberSetting("strength", "Jump Strength", 0.62, 0.42, 1.2, 0.02));

	private boolean jumpWasPressed;
	private int cooldown;

	public HighJumpModule() {
		super("high_jump", "HighJump", "Makes your normal jump higher.",
				Category.MOVEMENT, Keybind.NONE, CompatStatus.UNTESTED);
	}

	@Override
	protected void onEnabled() {
		jumpWasPressed = false;
		cooldown = 0;
	}

	@Override
	protected void onDisabled() {
		jumpWasPressed = false;
		cooldown = 0;
	}

	@Override
	public void onWorldChange(ClientWorld world) {
		jumpWasPressed = false;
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
		boolean pressed = client.currentScreen == null && client.options.jumpKey.isPressed();
		boolean justPressed = pressed && !jumpWasPressed;
		jumpWasPressed = pressed;
		if (!justPressed || cooldown > 0 || !player.isAlive() || player.isSpectator()
				|| !player.isOnGround() || player.isTouchingWater() || player.isClimbing()
				|| player.hasVehicle() || player.isGliding()) {
			return;
		}
		player.setVelocity(player.getVelocity().x, strength.getValue(), player.getVelocity().z);
		cooldown = 4;
	}
}
