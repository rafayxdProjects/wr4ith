package com.ghostclient.module.misc;

import com.ghostclient.keybind.Keybind;
import com.ghostclient.module.Category;
import com.ghostclient.module.CompatStatus;
import com.ghostclient.module.Module;
import com.ghostclient.setting.NumberSetting;

/**
 * Raises the chat history limit above the vanilla 100 lines. The chat hook reads
 * {@link #getHistoryLimit()} for the stored message limit. This changes only how many
 * lines this client keeps in its chat HUD.
 */
public final class BetterChatModule extends Module {
	private final NumberSetting history = addSetting(
			new NumberSetting("history", "History Lines", 500.0, 100.0, 2000.0, 50.0));

	public BetterChatModule() {
		super("better_chat", "BetterChat", "Keeps more chat history than the vanilla 100 lines.",
				Category.MISC, Keybind.NONE, CompatStatus.UNTESTED);
	}

	/** Current history limit; called by the chat hook while the module is enabled. */
	public int getHistoryLimit() {
		return (int) Math.round(history.getValue());
	}
}
