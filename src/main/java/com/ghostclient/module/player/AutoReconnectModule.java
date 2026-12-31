package com.ghostclient.module.player;

import com.ghostclient.GhostClient;
import com.ghostclient.event.DisconnectEvent;
import com.ghostclient.keybind.Keybind;
import com.ghostclient.module.Category;
import com.ghostclient.module.Module;
import com.ghostclient.setting.NumberSetting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.multiplayer.ConnectScreen;
import net.minecraft.client.network.ServerAddress;
import net.minecraft.client.network.ServerInfo;
import net.minecraft.client.world.ClientWorld;

/**
 * Reconnects to the last server after a disconnect. The attempt count is limited and
 * resets after a successful join, so a dead server cannot cause an endless loop.
 */
public final class AutoReconnectModule extends Module {
	private final NumberSetting delay = addSetting(
			new NumberSetting("delay", "Delay (s)", 5.0, 1.0, 60.0, 1.0));
	private final NumberSetting maxAttempts = addSetting(
			new NumberSetting("max_attempts", "Max Attempts", 3.0, 1.0, 10.0, 1.0));

	private int attempts;
	private long nextAttemptAtMs;
	private boolean pending;

	public AutoReconnectModule() {
		super("auto_reconnect", "AutoReconnect", "Reconnects to the last server after an unexpected disconnect.",
				Category.PLAYER, Keybind.NONE);
	}

	@Override
	protected void onEnabled() {
		attempts = 0;
		pending = false;
		nextAttemptAtMs = 0L;
	}

	@Override
	protected void onDisabled() {
		pending = false;
		nextAttemptAtMs = 0L;
	}

	@Override
	public void onWorldChange(ClientWorld world) {
		if (world != null) {
			attempts = 0;
			pending = false;
		}
	}

	@Override
	public void onDisconnect(DisconnectEvent event) {
		if (!isEnabled() || attempts >= Math.round(maxAttempts.getValue())) {
			return;
		}
		ServerInfo info = lastServer();
		if (info == null || info.address == null || info.address.isBlank()) {
			return;
		}
		pending = true;
		nextAttemptAtMs = System.currentTimeMillis() + (long) (delay.getValue() * 1000.0);
	}

	@Override
	public void onTick(MinecraftClient client) {
		if (!pending) {
			return;
		}
		if (client.player != null && client.world != null) {
			pending = false;
			attempts = 0;
			return;
		}
		if (client.currentScreen instanceof ConnectScreen) {
			return;
		}
		if (System.currentTimeMillis() < nextAttemptAtMs) {
			return;
		}
		ServerInfo info = lastServer();
		if (info == null || info.address == null || info.address.isBlank()) {
			pending = false;
			return;
		}
		pending = false;
		attempts++;
		try {
			ServerAddress address = ServerAddress.parse(info.address);
			ConnectScreen.connect(client.currentScreen, client, address, info, false, null);
		} catch (RuntimeException e) {
			attempts = 0;
		}
	}

	private static ServerInfo lastServer() {
		GhostClient ghost = GhostClient.get();
		return ghost == null ? null : ghost.getLastServerInfo();
	}
}
