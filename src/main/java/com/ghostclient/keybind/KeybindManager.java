package com.ghostclient.keybind;

import com.ghostclient.GhostClient;
import com.ghostclient.gui.ClickGui;
import com.ghostclient.module.Category;
import com.ghostclient.module.Module;
import com.ghostclient.module.ModuleManager;
import net.minecraft.client.MinecraftClient;
import org.lwjgl.glfw.GLFW;

/**
 * Polls the menu keys and every module keybind from the client tick.
 * Polling stops while any screen is open, so typing in chat never opens a menu
 * and never toggles modules.
 */
public final class KeybindManager {
	public static final int DEFAULT_GUI_KEY = GLFW.GLFW_KEY_RIGHT_SHIFT;
	public static final int DEFAULT_ANARCHY_KEY = GLFW.GLFW_KEY_LEFT_ALT;

	private final ModuleManager moduleManager;
	private final Keybind guiKey = new Keybind(DEFAULT_GUI_KEY);
	private final Keybind anarchyKey = new Keybind(DEFAULT_ANARCHY_KEY);

	public KeybindManager(ModuleManager moduleManager) {
		this.moduleManager = moduleManager;
	}

	public Keybind getGuiKey() {
		return guiKey;
	}

	public Keybind getAnarchyKey() {
		return anarchyKey;
	}

	public void onTick(MinecraftClient client) {
		if (client.currentScreen != null) {
			// Track held keys while a screen is open so closing a screen never fires a stale press.
			guiKey.sync(client);
			anarchyKey.sync(client);
			for (Module module : moduleManager.getModules()) {
				module.getKeybind().sync(client);
			}
			return;
		}

		// Left Alt opens the existing WR4ITH menu on the Anarchy section. It never touches module keybinds.
		if (anarchyKey.pollPressed(client)) {
			if (client.player != null && client.world != null) {
				client.setScreen(new ClickGui(Category.ANARCHY));
			}
			return;
		}

		if (guiKey.pollPressed(client)) {
			client.setScreen(new ClickGui());
			return;
		}

		boolean changed = false;
		for (Module module : moduleManager.getModules()) {
			if (module.getKeybind().pollPressed(client)) {
				module.toggle();
				changed = true;
			}
		}

		if (changed && GhostClient.get() != null) {
			GhostClient.get().getConfigManager().save();
		}
	}

}
