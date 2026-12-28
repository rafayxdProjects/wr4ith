package com.ghostclient.module.combat;

import com.ghostclient.GhostClient;
import com.ghostclient.event.ChatMessageEvent;
import com.ghostclient.keybind.Keybind;
import com.ghostclient.module.Category;
import com.ghostclient.module.Module;
import com.ghostclient.setting.NumberSetting;
import com.ghostclient.setting.StringSetting;
import java.util.Locale;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayNetworkHandler;
import net.minecraft.client.network.ClientPlayerEntity;

/**
 * Sends a configurable chat message after a victory line appears in chat.
 * A cooldown prevents duplicate messages when the server repeats the victory line.
 */
public final class AutoGgModule extends Module {
	private static final String[] VICTORY_PATTERNS = {
			"you won", "victory", "won the game", "match won", "game won", "winner:", "[win]"
	};

	private final StringSetting message = addSetting(
			new StringSetting("message", "Message", "GG!", 120));
	private final NumberSetting cooldown = addSetting(
			new NumberSetting("cooldown", "Cooldown (s)", 10.0, 1.0, 60.0, 1.0));

	private long lastSentNanos;

	public AutoGgModule() {
		super("auto_gg", "Auto GG", "Sends a message after a confirmed victory.", Category.COMBAT, Keybind.NONE);
	}

	@Override
	protected void onEnabled() {
		lastSentNanos = 0L;
	}

	@Override
	protected void onDisabled() {
		lastSentNanos = 0L;
	}

	@Override
	public void onChatMessage(ChatMessageEvent event) {
		String text = event.message().getString();
		if (text == null || text.isEmpty() || text.contains("[" + GhostClient.MOD_NAME + "]")) {
			return;
		}
		String lower = text.toLowerCase(Locale.ROOT);
		boolean victory = false;
		for (String pattern : VICTORY_PATTERNS) {
			if (lower.contains(pattern)) {
				victory = true;
				break;
			}
		}
		if (!victory) {
			return;
		}

		long now = System.nanoTime();
		long cooldownNanos = (long) (cooldown.getValue() * 1_000_000_000.0);
		if (lastSentNanos != 0L && now - lastSentNanos < cooldownNanos) {
			return;
		}
		String outgoing = message.getValue().trim();
		if (outgoing.isEmpty()) {
			return;
		}
		MinecraftClient client = MinecraftClient.getInstance();
		ClientPlayerEntity player = client.player;
		ClientPlayNetworkHandler networkHandler = player == null ? null : player.networkHandler;
		if (player == null || networkHandler == null) {
			return;
		}
		networkHandler.sendChatMessage(outgoing);
		lastSentNanos = now;
	}
}
