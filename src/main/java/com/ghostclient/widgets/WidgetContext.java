package com.ghostclient.widgets;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.world.ClientWorld;

/**
 * Read-only game data for one widget update. Built once per frame (or per preview frame)
 * and shared by every widget, so no widget reads globals or registers hooks.
 */
public final class WidgetContext {
	private final MinecraftClient client;
	private final TextRenderer textRenderer;
	private final boolean preview;
	private final float delta;
	private final boolean animations;
	private final int accent;

	public WidgetContext(MinecraftClient client, TextRenderer textRenderer, boolean preview, float delta,
			boolean animations, int accent) {
		this.client = client;
		this.textRenderer = textRenderer;
		this.preview = preview;
		this.delta = delta;
		this.animations = animations;
		this.accent = accent;
	}

	public MinecraftClient client() {
		return client;
	}

	public TextRenderer textRenderer() {
		return textRenderer;
	}

	/** True while the editor draws its preview. Widgets may show sample data when no game is running. */
	public boolean isPreview() {
		return preview;
	}

	public float delta() {
		return delta;
	}

	public boolean animations() {
		return animations;
	}

	public int accent() {
		return accent;
	}

	public ClientPlayerEntity player() {
		return client.player;
	}

	public ClientWorld world() {
		return client.world;
	}
}
