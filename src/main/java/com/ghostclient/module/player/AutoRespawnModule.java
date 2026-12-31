package com.ghostclient.module.player;

import com.ghostclient.keybind.Keybind;
import com.ghostclient.module.Category;
import com.ghostclient.module.Module;
import com.ghostclient.setting.NumberSetting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.DeathScreen;
import net.minecraft.client.network.ClientPlayerEntity;

/** Sends the respawn request after death once the delay has passed. */
public final class AutoRespawnModule extends Module {
	private final NumberSetting delay = addSetting(
			new NumberSetting("delay", "Delay (ticks)", 5.0, 0.0, 60.0, 1.0));

	private int ticks;

	public AutoRespawnModule() {
		super("auto_respawn", "AutoRespawn", "Automatically respawns after death.",
				Category.PLAYER, Keybind.NONE);
	}

	@Override
	protected void onEnabled() {
		ticks = 0;
	}

	@Override
	protected void onDisabled() {
		ticks = 0;
	}

	@Override
	public void onTick(MinecraftClient client) {
		ClientPlayerEntity player = client.player;
		if (player == null || client.world == null) {
			ticks = 0;
			return;
		}
		boolean dead = player.isDead() || player.getHealth() <= 0.0F;
		if (!dead || !(client.currentScreen instanceof DeathScreen)) {
			ticks = 0;
			return;
		}
		ticks++;
		if (ticks >= Math.round(delay.getValue())) {
			ticks = 0;
			player.requestRespawn();
		}
	}
}
