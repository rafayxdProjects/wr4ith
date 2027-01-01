package com.ghostclient.module.player;

import com.ghostclient.compat.ActionType;
import com.ghostclient.compat.CompatMonitor;
import com.ghostclient.keybind.Keybind;
import com.ghostclient.module.Category;
import com.ghostclient.module.CompatStatus;
import com.ghostclient.module.Module;
import com.ghostclient.setting.BoolSetting;
import com.ghostclient.setting.NumberSetting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayNetworkHandler;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.network.packet.c2s.play.PlayerMoveC2SPacket;

/**
 * Sends a movement packet with onGround set to false while you move on the ground.
 * The server then does not add sprint exhaustion. It only sends this packet through
 * the compatibility gate, which non-Off profiles can refuse. Servers with movement
 * checks can correct or reject it.
 */
public final class AntiHungerModule extends Module {
	private final BoolSetting onlySprinting = addSetting(
			new BoolSetting("only_sprinting", "Only When Sprinting", true));
	private final NumberSetting interval = addSetting(
			new NumberSetting("interval", "Interval (ticks)", 1.0, 1.0, 10.0, 1.0));

	private int cooldown;

	public AntiHungerModule() {
		super("anti_hunger", "AntiHunger", "Reduces sprint hunger loss by changing the on-ground packet flag.",
				Category.PLAYER, Keybind.NONE, CompatStatus.UNTESTED);
	}

	@Override
	protected void onEnabled() {
		cooldown = 0;
	}

	@Override
	protected void onDisabled() {
		cooldown = 0;
	}

	@Override
	public void onWorldChange(ClientWorld world) {
		cooldown = 0;
	}

	@Override
	public void onTick(MinecraftClient client) {
		ClientPlayerEntity player = client.player;
		ClientWorld world = client.world;
		ClientPlayNetworkHandler networkHandler = client.getNetworkHandler();
		if (player == null || world == null || networkHandler == null) {
			return;
		}
		if (cooldown > 0) {
			cooldown--;
			return;
		}
		if (!player.isAlive() || player.isSpectator() || !player.isOnGround() || player.isTouchingWater()
				|| player.isClimbing() || player.hasVehicle() || player.isGliding() || player.getAbilities().flying) {
			return;
		}
		if (onlySprinting.getValue() && !player.isSprinting()) {
			return;
		}
		if (!CompatMonitor.allowAction(ActionType.MOVEMENT_PACKET, 0.0)) {
			return;
		}
		networkHandler.sendPacket(new PlayerMoveC2SPacket.OnGroundOnly(false, false));
		cooldown = Math.max(1, (int) Math.round(interval.getValue())) - 1;
	}
}
