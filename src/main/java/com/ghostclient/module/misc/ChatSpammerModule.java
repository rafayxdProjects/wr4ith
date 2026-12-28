package com.ghostclient.module.misc;

import com.ghostclient.keybind.Keybind;
import com.ghostclient.module.Category;
import com.ghostclient.module.Module;
import com.ghostclient.setting.BoolSetting;
import com.ghostclient.setting.NumberSetting;
import com.ghostclient.setting.StringSetting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.world.ClientWorld;

/**
 * Repeats a custom message in chat on a fixed interval.
 * Private testing only. Uses a minimum interval of 3 seconds and pauses while
 * any screen (chat, inventory, GUI) is open, so it stays within common chat limits.
 */
public final class ChatSpammerModule extends Module {
	private static final double MIN_INTERVAL_SECONDS = 3.0;

	private final StringSetting message = addSetting(
			new StringSetting("message", "Message", "Hello!", 180));
	private final NumberSetting interval = addSetting(
			new NumberSetting("interval", "Interval (s)", 5.0, MIN_INTERVAL_SECONDS, 120.0, 0.5));
	private final BoolSetting started = addSetting(
			new BoolSetting("started", "Started", false));

	private int ticks;

	public ChatSpammerModule() {
		super("chat_spammer", "Chat Spammer", "Sends a repeated chat message (private testing only).", Category.MISC, Keybind.NONE);
	}

	@Override
	protected void onEnabled() {
		ticks = 0;
		started.set(true);
	}

	@Override
	protected void onDisabled() {
		// Stop at once: no pending message is sent after the module is turned off.
		ticks = 0;
		started.set(false);
	}

	@Override
	public void onWorldChange(ClientWorld world) {
		ticks = 0;
	}

	@Override
	public void onTick(MinecraftClient client) {
		if (client.player == null || client.world == null) {
			return;
		}
		if (!started.getValue()) {
			ticks = 0;
			return;
		}

		int intervalTicks = Math.max(1, (int) Math.round(interval.getValue() * 20.0));
		if (ticks < intervalTicks) {
			ticks++;
		}
		if (ticks < intervalTicks) {
			return;
		}

		String text = message.getValue().trim();
		// Wait while a screen is open: the player may be typing or the server may not accept chat.
		if (text.isEmpty() || client.currentScreen != null) {
			return;
		}
		ticks = 0;
		client.player.networkHandler.sendChatMessage(text);
	}
}
