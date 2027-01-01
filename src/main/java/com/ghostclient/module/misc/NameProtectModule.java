package com.ghostclient.module.misc;

import com.ghostclient.keybind.Keybind;
import com.ghostclient.module.Category;
import com.ghostclient.module.CompatStatus;
import com.ghostclient.module.Module;
import com.ghostclient.setting.StringSetting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.text.Text;

/** Replaces your own player name in incoming chat with a custom alias on this client. */
public final class NameProtectModule extends Module {
	private final StringSetting alias = addSetting(
			new StringSetting("alias", "Alias", "Player", 24));

	public NameProtectModule() {
		super("name_protect", "NameProtect", "Hides your name in chat with a custom alias.",
				Category.MISC, Keybind.NONE, CompatStatus.UNTESTED);
	}

	/** Called by the chat mixin; returns the original text when there is nothing to replace. */
	public Text applyProtection(Text message) {
		if (!isEnabled() || message == null) {
			return message;
		}
		String replacement = alias.getValue().trim();
		if (replacement.isEmpty()) {
			return message;
		}
		MinecraftClient client = MinecraftClient.getInstance();
		String ownName = client == null || client.getSession() == null ? null : client.getSession().getUsername();
		if (ownName == null || ownName.isEmpty()) {
			return message;
		}
		String original = message.getString();
		if (!original.contains(ownName)) {
			return message;
		}
		return Text.literal(original.replace(ownName, replacement)).setStyle(message.getStyle());
	}
}
