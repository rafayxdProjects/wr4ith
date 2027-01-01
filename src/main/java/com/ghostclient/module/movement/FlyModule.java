package com.ghostclient.module.movement;

import com.ghostclient.keybind.Keybind;
import com.ghostclient.module.Category;
import com.ghostclient.module.CompatStatus;
import com.ghostclient.module.Module;
import com.ghostclient.setting.NumberSetting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.player.PlayerAbilities;

/**
 * Turns on the vanilla flying movement locally. Hold jump while in the air to start
 * flying; land to stop. The server does not grant flight, so a server with movement
 * checks can reject or undo it. The original ability values are restored when the module
 * is turned off or the world changes.
 */
public final class FlyModule extends Module {
	private final NumberSetting speed = addSetting(
			new NumberSetting("speed", "Fly Speed", 0.10, 0.05, 0.5, 0.05));

	private ClientPlayerEntity trackedPlayer;
	private boolean savedAllowFlying;
	private boolean savedFlying;
	private float savedFlySpeed;

	public FlyModule() {
		super("fly", "Fly", "Lets you fly locally. Servers may reject this.",
				Category.MOVEMENT, Keybind.NONE, CompatStatus.UNTESTED);
	}

	@Override
	protected void onEnabled() {
		trackedPlayer = null;
	}

	@Override
	protected void onDisabled() {
		restore();
	}

	@Override
	public void onWorldChange(ClientWorld world) {
		restore();
	}

	@Override
	public void onTick(MinecraftClient client) {
		ClientPlayerEntity player = client.player;
		if (player == null || client.world == null) {
			return;
		}
		PlayerAbilities abilities = player.getAbilities();
		if (player != trackedPlayer) {
			restore();
			trackedPlayer = player;
			savedAllowFlying = abilities.allowFlying;
			savedFlying = abilities.flying;
			savedFlySpeed = abilities.getFlySpeed();
		}
		if (!player.isAlive() || player.isSpectator()) {
			abilities.flying = savedFlying;
			return;
		}
		abilities.allowFlying = true;
		abilities.setFlySpeed(speed.getValue().floatValue());
		boolean jump = client.currentScreen == null && client.options.jumpKey.isPressed();
		if (jump && !player.isOnGround()) {
			abilities.flying = true;
		} else if (abilities.flying && player.isOnGround() && !jump) {
			abilities.flying = false;
		}
		if (abilities.flying) {
			player.fallDistance = 0.0F;
		}
	}

	private void restore() {
		if (trackedPlayer != null) {
			PlayerAbilities abilities = trackedPlayer.getAbilities();
			abilities.allowFlying = savedAllowFlying;
			abilities.flying = savedFlying;
			abilities.setFlySpeed(savedFlySpeed);
		}
		trackedPlayer = null;
	}
}
