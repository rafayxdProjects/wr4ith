package com.ghostclient.hud;

import com.ghostclient.event.Render2DEvent;
import com.ghostclient.gui.ClickGui;
import com.ghostclient.gui.GuiTheme;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.util.Window;
import net.minecraft.util.math.Vec3d;

/**
 * Renders the FPS, coordinates, speed and facing widgets and supports the HUD editor.
 */
public final class HudManager {
	private final List<HudWidget> widgets = new ArrayList<>();

	public HudManager() {
		for (HudWidget.Kind kind : HudWidget.Kind.values()) {
			widgets.add(new HudWidget(kind));
		}
	}

	public List<HudWidget> getWidgets() {
		return Collections.unmodifiableList(widgets);
	}

	public HudWidget get(String id) {
		for (HudWidget widget : widgets) {
			if (widget.getKind().getId().equals(id)) {
				return widget;
			}
		}
		return null;
	}

	public void resetAll() {
		for (HudWidget widget : widgets) {
			widget.reset();
		}
	}

	/** Called once per frame from the client event bus. */
	public void render(Render2DEvent event) {
		MinecraftClient client = MinecraftClient.getInstance();
		if (client.player == null || client.world == null) {
			return;
		}
		// The editor draws its own preview; do not draw a second HUD under it.
		if (client.currentScreen instanceof ClickGui) {
			return;
		}
		// Master HUD switch in Settings.
		if (com.ghostclient.GhostClient.get() != null && com.ghostclient.GhostClient.get().getClientSettings() != null
				&& !com.ghostclient.GhostClient.get().getClientSettings().isHudEnabled()) {
			return;
		}
		Window window = client.getWindow();
		int screenWidth = window.getScaledWidth();
		int screenHeight = window.getScaledHeight();
		TextRenderer tr = client.textRenderer;
		DrawContext context = event.context();

		for (HudWidget widget : widgets) {
			if (!widget.isEnabled()) {
				continue;
			}
			String label = labelFor(widget.getKind(), client);
			int widgetWidth = widgetWidth(tr, label);
			int widgetHeight = widgetHeight(tr);
			int x = xFor(widget, widgetWidth, screenWidth);
			int y = yFor(widget, widgetHeight, screenHeight);
			drawWidget(context, tr, widget, label, x, y, 1.0F);
		}
	}

	public static String labelFor(HudWidget.Kind kind, MinecraftClient client) {
		ClientPlayerEntity player = client.player;
		return switch (kind) {
			case FPS -> "FPS " + client.getCurrentFps();
			case COORDINATES -> player == null ? "XYZ --" : "XYZ " + player.getBlockX() + ", " + player.getBlockY() + ", " + player.getBlockZ();
			case SPEED -> {
				if (player == null) {
					yield "Speed --";
				}
				Vec3d velocity = player.getVelocity();
				double blocksPerSecond = Math.sqrt(velocity.x * velocity.x + velocity.z * velocity.z) * 20.0;
				yield "Speed " + String.format(Locale.ROOT, "%.1f", blocksPerSecond) + " b/s";
			}
			case DIRECTION -> player == null ? "Facing --" : "Facing " + switch (player.getHorizontalFacing()) {
				case NORTH -> "North";
				case SOUTH -> "South";
				case WEST -> "West";
				case EAST -> "East";
				default -> "?";
			};
		};
	}

	public static int widgetWidth(TextRenderer tr, String label) {
		return tr.getWidth(label) + 14;
	}

	public static int widgetHeight(TextRenderer tr) {
		return tr.fontHeight + 8;
	}

	public static int xFor(HudWidget widget, int widgetWidth, int areaWidth) {
		return (int) Math.round(widget.getX() * Math.max(0, areaWidth - widgetWidth));
	}

	public static int yFor(HudWidget widget, int widgetHeight, int areaHeight) {
		return (int) Math.round(widget.getY() * Math.max(0, areaHeight - widgetHeight));
	}

	public static void drawWidget(DrawContext context, TextRenderer tr, HudWidget widget, String label, int x, int y, float alpha) {
		int width = widgetWidth(tr, label);
		int height = widgetHeight(tr);
		GuiTheme.roundedFill(context, x, y, width, height, 5, GuiTheme.alpha(GuiTheme.PREVIEW_BG, 0.80F * alpha));
		GuiTheme.roundedFill(context, x, y, width, height, 5, GuiTheme.alpha(GuiTheme.BORDER, 0.75F * alpha));
		GuiTheme.roundedFill(context, x + 1, y + 1, width - 2, height - 2, 4, GuiTheme.alpha(GuiTheme.PREVIEW_BG, 0.86F * alpha));
		GuiTheme.roundedFill(context, x + 3, y + 3, 2, height - 6, 1, GuiTheme.alpha(GuiTheme.ACCENT, 0.9F * alpha));
		context.drawText(tr, label, x + 8, y + 4, GuiTheme.alpha(GuiTheme.TEXT, alpha), false);
	}
}
