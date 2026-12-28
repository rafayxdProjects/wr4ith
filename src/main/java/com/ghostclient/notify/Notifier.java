package com.ghostclient.notify;

import com.ghostclient.GhostClient;
import com.ghostclient.module.Module;
import net.minecraft.client.MinecraftClient;
import net.minecraft.text.MutableText;
import net.minecraft.text.Style;
import net.minecraft.text.Text;
import net.minecraft.text.TextColor;

/**
 * Central chat notifications for module state changes.
 * Called only from user actions (GUI click or keybind), never from config load.
 */
public final class Notifier {
	public static final int PREFIX_COLOR = 0x4169E1; // Navy blue
	public static final int MODULE_NAME_COLOR = 0xC8C8C8; // Light gray
	public static final int ON_COLOR = 0xFFFFFF; // White
	public static final int OFF_COLOR = 0xAAAAAA; // Gray

	private Notifier() {
	}

	public static void on(Module module) {
		send(module, " Turned on ", ON_COLOR);
	}

	public static void off(Module module) {
		send(module, " Turned off ", OFF_COLOR);
	}

	private static boolean isEnabled() {
		GhostClient ghost = GhostClient.get();
		return ghost != null && ghost.getClientSettings() != null
				&& ghost.getClientSettings().isNotificationsEnabled();
	}

	/** General one-line info message, used by combat notifications and statistics. */
	public static void info(String message, int messageColor) {
		if (!isEnabled() || message == null || message.isEmpty()) {
			return;
		}
		MinecraftClient client = MinecraftClient.getInstance();
		if (client == null || client.inGameHud == null || client.player == null || client.world == null) {
			return;
		}
		MutableText prefix = Text.literal("[" + GhostClient.MOD_NAME + "] ")
				.setStyle(Style.EMPTY.withColor(TextColor.fromRgb(PREFIX_COLOR)));
		MutableText body = Text.literal(message)
				.setStyle(Style.EMPTY.withColor(TextColor.fromRgb(messageColor)));
		client.inGameHud.getChatHud().addMessage(prefix.append(body));
	}

	private static void send(Module module, String action, int actionColor) {
		if (!isEnabled()) {
			return;
		}
		MinecraftClient client = MinecraftClient.getInstance();
		if (client == null || client.inGameHud == null || client.player == null || client.world == null) {
			return;
		}
		MutableText prefix = Text.literal("[" + GhostClient.MOD_NAME + "]")
				.setStyle(Style.EMPTY.withColor(TextColor.fromRgb(PREFIX_COLOR)));
		MutableText verb = Text.literal(action)
				.setStyle(Style.EMPTY.withColor(TextColor.fromRgb(actionColor)));
		MutableText name = Text.literal(module.getName())
				.setStyle(Style.EMPTY.withColor(TextColor.fromRgb(MODULE_NAME_COLOR)));
		client.inGameHud.getChatHud().addMessage(prefix.append(verb).append(name));
	}
}
