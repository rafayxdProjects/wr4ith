package com.ghostclient.module.movement;

import com.ghostclient.keybind.Keybind;
import com.ghostclient.module.Category;
import com.ghostclient.module.CompatStatus;
import com.ghostclient.module.Module;
import com.ghostclient.setting.BoolSetting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;

/** Keeps the player sprinting while moving forward, like holding the sprint key. */
public final class SprintModule extends Module {
	private final BoolSetting requireForward = addSetting(
			new BoolSetting("require_forward", "Require Forward", true));

	public SprintModule() {
		super("sprint", "Sprint", "Automatically sprints while you move forward.",
				Category.MOVEMENT, Keybind.NONE, CompatStatus.UNTESTED);
	}

	@Override
	public void onTick(MinecraftClient client) {
		ClientPlayerEntity player = client.player;
		if (player == null || client.world == null || client.currentScreen != null) {
			return;
		}
		if (!player.isAlive() || player.isSpectator() || player.hasVehicle()) {
			return;
		}
		if (player.isSneaking() || player.isUsingItem() || player.isTouchingWater() || player.isGliding()) {
			return;
		}
		boolean forward = player.input != null && player.input.playerInput != null
				&& player.input.playerInput.forward();
		if (requireForward.getValue() && !forward) {
			return;
		}
		if (player.getHungerManager().getFoodLevel() > 6) {
			player.setSprinting(true);
		}
	}
}
