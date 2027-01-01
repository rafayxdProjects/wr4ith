package com.ghostclient.module.misc;

import com.ghostclient.keybind.Keybind;
import com.ghostclient.module.Category;
import com.ghostclient.module.CompatStatus;
import com.ghostclient.module.Module;
import com.ghostclient.setting.BoolSetting;
import com.ghostclient.setting.NumberSetting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.world.ClientWorld;

/** Small periodic actions (turn, jump) so a normal AFK kick timer does not start. */
public final class AntiAfkModule extends Module {
	private final NumberSetting interval = addSetting(
			new NumberSetting("interval", "Interval (s)", 15.0, 5.0, 60.0, 1.0));
	private final BoolSetting rotate = addSetting(
			new BoolSetting("rotate", "Turn View", true));
	private final BoolSetting jump = addSetting(
			new BoolSetting("jump", "Jump", true));

	private int ticks;
	private int sneakTicks;
	private boolean forcedSneak;

	public AntiAfkModule() {
		super("anti_afk", "AntiAFK", "Turns and jumps at a fixed interval so you stay active.",
				Category.MISC, Keybind.NONE, CompatStatus.UNTESTED);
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
		ticks = 0;
		sneakTicks = 0;
		forcedSneak = false;
	}

	@Override
	public void onTick(MinecraftClient client) {
		ClientPlayerEntity player = client.player;
		if (player == null || client.world == null || !player.isAlive() || player.isSpectator()) {
			return;
		}
		if (sneakTicks > 0) {
			sneakTicks--;
			if (!player.isSneaking()) {
				player.setSneaking(true);
				forcedSneak = true;
			}
		} else if (forcedSneak) {
			forcedSneak = false;
			player.setSneaking(client.options.sneakKey.isPressed());
		}
		ticks++;
		int period = Math.max(1, (int) Math.round(interval.getValue() * 20.0));
		if (ticks < period) {
			return;
		}
		ticks = 0;
		if (rotate.getValue()) {
			player.setYaw(player.getYaw() + 45.0F);
		}
		if (jump.getValue() && player.isOnGround() && !player.isTouchingWater() && !player.hasVehicle()) {
			player.setVelocity(player.getVelocity().x, 0.42, player.getVelocity().z);
		}
		sneakTicks = 2;
	}
}
