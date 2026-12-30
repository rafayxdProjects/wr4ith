package com.ghostclient.module.player;

import com.ghostclient.compat.ActionType;
import com.ghostclient.compat.CompatMonitor;
import com.ghostclient.keybind.Keybind;
import com.ghostclient.module.Category;
import com.ghostclient.module.Module;
import com.ghostclient.setting.NumberSetting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayNetworkHandler;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.network.packet.c2s.play.PlayerMoveC2SPacket;

/**
 * Sends an on-ground movement packet while falling so the server resets fall distance.
 * Intended for private testing worlds only.
 */
public final class NoFallModule extends Module {
	private final NumberSetting minFall = addSetting(
			new NumberSetting("min_fall", "Min Fall Distance", 2.5, 1.0, 10.0, 0.5));

	public NoFallModule() {
		super("no_fall", "NoFall", "Prevents fall damage. Use only in private testing worlds.", Category.PLAYER, Keybind.NONE);
	}

	@Override
	public void onTick(MinecraftClient client) {
		ClientPlayerEntity player = client.player;
		ClientPlayNetworkHandler networkHandler = client.getNetworkHandler();
		if (player == null || client.world == null || networkHandler == null) {
			return;
		}
		if (!player.isAlive() || player.isSpectator() || player.getAbilities().flying) {
			return;
		}
		if (player.isGliding() || player.isTouchingWater() || player.isClimbing() || player.hasVehicle()) {
			return;
		}
		if (player.isOnGround() || player.fallDistance < minFall.getValue()) {
			return;
		}
		// Profiles can refuse non-vanilla movement packets; the module stays on but idle.
		if (!CompatMonitor.allowAction(ActionType.MOVEMENT_PACKET, 0.0)) {
			return;
		}
		networkHandler.sendPacket(new PlayerMoveC2SPacket.OnGroundOnly(true, false));
	}
}
