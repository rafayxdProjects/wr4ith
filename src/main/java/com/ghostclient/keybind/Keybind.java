package com.ghostclient.keybind;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.util.InputUtil;

/**
 * A single keyboard binding (GLFW key code). NONE means unbound.
 */
public final class Keybind {
	public static final int NONE = -1;

	private final int defaultKey;
	private int key;
	private boolean wasDown;

	public Keybind(int defaultKey) {
		this.defaultKey = defaultKey;
		this.key = defaultKey;
	}

	public int getKey() {
		return key;
	}

	public int getDefaultKey() {
		return defaultKey;
	}

	public void setKey(int key) {
		this.key = key < 0 ? NONE : key;
		this.wasDown = false;
	}

	public boolean isBound() {
		return key > 0 && key != NONE;
	}

	public String getName() {
		if (!isBound()) {
			return "NONE";
		}
		try {
			return InputUtil.Type.KEYSYM.createFromCode(key).getLocalizedText().getString();
		} catch (RuntimeException e) {
			return "Key " + key;
		}
	}

	public boolean isDown(MinecraftClient client) {
		return isBound() && InputUtil.isKeyPressed(client.getWindow(), key);
	}

	/**
	 * Returns true once when the bound key goes from released to pressed.
	 */
	public boolean pollPressed(MinecraftClient client) {
		boolean down = isDown(client);
		boolean pressed = down && !wasDown;
		wasDown = down;
		return pressed;
	}

	/**
	 * Records the current physical key state without firing a press.
	 */
	public void sync(MinecraftClient client) {
		wasDown = isDown(client);
	}

	public void reset() {
		wasDown = false;
	}
}
