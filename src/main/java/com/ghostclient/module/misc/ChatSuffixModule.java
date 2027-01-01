package com.ghostclient.module.misc;

import com.ghostclient.keybind.Keybind;
import com.ghostclient.module.Category;
import com.ghostclient.module.CompatStatus;
import com.ghostclient.module.Module;
import com.ghostclient.setting.StringSetting;
import net.minecraft.client.MinecraftClient;

/** Adds a short text suffix to every chat message you send. Commands are not changed. */
public final class ChatSuffixModule extends Module {
	private final StringSetting suffix = addSetting(
			new StringSetting("suffix", "Suffix", " | WR4ITH", 48));

	public ChatSuffixModule() {
		super("chat_suffix", "ChatSuffix", "Adds a suffix to the chat messages you send.",
				Category.MISC, Keybind.NONE, CompatStatus.UNTESTED);
	}

	/** Called by the network mixin for every outgoing chat message. */
	public String applySuffix(String content) {
		if (!isEnabled() || content == null) {
			return content;
		}
		String add = suffix.getValue();
		if (add.isEmpty() || content.endsWith(add)) {
			return content;
		}
		String result = content + add;
		return result.length() > 256 ? content : result;
	}
}
