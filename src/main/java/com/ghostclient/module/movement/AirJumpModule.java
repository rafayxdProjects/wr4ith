package com.ghostclient.module.movement;

import com.ghostclient.keybind.Keybind;
import com.ghostclient.module.Category;
import com.ghostclient.module.CompatStatus;
import com.ghostclient.module.Module;
import com.ghostclient.setting.NumberSetting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.world.ClientWorld;

/** Lets you jump again in the air a limited number of times before you land. */
public final class AirJumpModule extends Module {
	private final NumberSetting maxJumps = addSetting(
			new NumberSetting("max_jumps", "Air Jumps", 1.0, 1.0, 5.0, 1.0));
	private final NumberSetting strength = addSetting(
			new NumberSetting("strength", "Jump Strength", 0.42, 0.2, 0.8, 0.02));

	private boolean jumpWasPressed;
	private int jumpsUsed;
	private int cooldown;

	public AirJumpModule() {
		super("air_jump", "AirJump", "Lets you jump again while in the air.",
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
		jumpWasPressed = false;
		jumpsUsed = 0;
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
		if (player.isOnGround() || player.isTouchingWater() || player.isClimbing()) {
			jumpsUsed = 0;
		}
		boolean pressed = client.currentScreen == null && client.options.jumpKey.isPressed();
		boolean justPressed = pressed && !jumpWasPressed;
		jumpWasPressed = pressed;
		if (!justPressed || cooldown > 0 || !player.isAlive() || player.isSpectator()
				|| player.isOnGround() || player.isTouchingWater() || player.isClimbing()
				|| player.hasVehicle() || player.isGliding()) {
			return;
		}
		if (jumpsUsed >= Math.round(maxJumps.getValue())) {
			return;
		}
		player.setVelocity(player.getVelocity().x, strength.getValue(), player.getVelocity().z);
		jumpsUsed++;
		cooldown = 4;
	}
}
