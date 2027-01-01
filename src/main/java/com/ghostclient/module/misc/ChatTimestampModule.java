package com.ghostclient.module.misc;

import com.ghostclient.keybind.Keybind;
import com.ghostclient.module.Category;
import com.ghostclient.module.CompatStatus;
import com.ghostclient.module.Module;
import com.ghostclient.setting.BoolSetting;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import net.minecraft.client.MinecraftClient;
import net.minecraft.text.Text;

/** Prefixes incoming chat lines with the local time. */
public final class ChatTimestampModule extends Module {
	private static final DateTimeFormatter HOUR_MINUTE = DateTimeFormatter.ofPattern("HH:mm");
	private static final DateTimeFormatter HOUR_MINUTE_SECOND = DateTimeFormatter.ofPattern("HH:mm:ss");

	private final BoolSetting showSeconds = addSetting(
			new BoolSetting("seconds", "Show Seconds", false));

	public ChatTimestampModule() {
		super("chat_timestamp", "ChatTimestamp", "Shows the local time in front of chat messages.",
				Category.MISC, Keybind.NONE, CompatStatus.UNTESTED);
	}

	/** Called by the chat mixin; returns the original text when the module is off. */
	public Text applyTimestamp(Text message) {
		if (!isEnabled() || message == null) {
			return message;
		}
		String time = LocalTime.now().format(showSeconds.getValue() ? HOUR_MINUTE_SECOND : HOUR_MINUTE);
		return Text.literal("[" + time + "] ").append(message);
	}
}
