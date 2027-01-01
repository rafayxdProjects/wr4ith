package com.ghostclient.module.misc;

import com.ghostclient.keybind.Keybind;
import com.ghostclient.module.Category;
import com.ghostclient.module.CompatStatus;
import com.ghostclient.module.Module;
import com.ghostclient.setting.NumberSetting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.text.Text;

/** Disconnects from the current server when your health drops to the configured value. */
public final class AutoDisconnectModule extends Module {
	private final NumberSetting health = addSetting(
			new NumberSetting("health", "Health", 6.0, 1.0, 20.0, 1.0));

	public AutoDisconnectModule() {
		super("auto_disconnect", "AutoDisconnect", "Leaves the server when your health is low.",
				Category.MISC, Keybind.NONE, CompatStatus.UNTESTED);
	}

	@Override
	public void onTick(MinecraftClient client) {
		ClientPlayerEntity player = client.player;
		if (player == null || client.world == null || !player.isAlive()) {
			return;
		}
		if (player.getHealth() > health.getValue()) {
			return;
		}
		// Turn off first so the disconnect cannot trigger another tick.
		setEnabled(false);
		client.disconnect(Text.literal("WR4ITH AutoDisconnect: low health"));
	}
}
