package com.ghostclient.render;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.util.Window;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import org.joml.Vector3f;

/**
 * Shared 2D drawing for projected 3D boxes (ESP).
 */
public final class EspRenderer {
	private static final Vector3f CORNER = new Vector3f();
	private static final Vector3f POINT = new Vector3f();

	private EspRenderer() {
	}

	public static Box interpolatedBox(Entity entity, float tickProgress) {
		Vec3d lerped = entity.getLerpedPos(tickProgress);
		double dx = lerped.x - entity.getX();
		double dy = lerped.y - entity.getY();
		double dz = lerped.z - entity.getZ();
		return entity.getBoundingBox().offset(dx, dy, dz);
	}

	/**
	 * Projects the eight corners of a world box and draws a screen-space rectangle.
	 *
	 * @param color          ARGB outline color
	 * @param fill           draw a faint translucent fill
	 * @param label          optional label drawn above the box
	 * @param healthFraction 0..1 to draw a health bar, or a negative value to skip it
	 */
	public static void drawBox(DrawContext context, Box box, int color, boolean fill, String label, float healthFraction) {
		drawBox(context, box, color, fill, true, label, healthFraction);
	}

	/**
	 * Same as {@link #drawBox(DrawContext, Box, int, boolean, String, float)} but the 1px outline can be turned off.
	 */
	public static void drawBox(DrawContext context, Box box, int color, boolean fill, boolean outline, String label,
			float healthFraction) {
		float minX = Float.MAX_VALUE;
		float minY = Float.MAX_VALUE;
		float maxX = -Float.MAX_VALUE;
		float maxY = -Float.MAX_VALUE;

		for (int i = 0; i < 8; i++) {
			double x = (i & 1) == 0 ? box.minX : box.maxX;
			double y = (i & 2) == 0 ? box.minY : box.maxY;
			double z = (i & 4) == 0 ? box.minZ : box.maxZ;
			if (!RenderMatrices.project(x, y, z, CORNER)) {
				return;
			}
			minX = Math.min(minX, CORNER.x);
			minY = Math.min(minY, CORNER.y);
			maxX = Math.max(maxX, CORNER.x);
			maxY = Math.max(maxY, CORNER.y);
		}

		Window window = MinecraftClient.getInstance().getWindow();
		int screenWidth = window.getScaledWidth();
		int screenHeight = window.getScaledHeight();

		int x1 = Math.round(minX);
		int y1 = Math.round(minY);
		int x2 = Math.round(maxX);
		int y2 = Math.round(maxY);
		if (x2 - x1 < 2) {
			x2 = x1 + 2;
		}
		if (y2 - y1 < 2) {
			y2 = y1 + 2;
		}
		if (x2 < -8 || y2 < -8 || x1 > screenWidth + 8 || y1 > screenHeight + 8) {
			return;
		}
		if (x2 - x1 > 6000 || y2 - y1 > 6000) {
			return;
		}

		if (fill) {
			context.fill(x1, y1, x2, y2, withAlpha(color, outline ? 0.12F : 0.28F));
		}
		if (outline) {
			// 1px outline drawn with four fills so it stays crisp at any GUI scale.
			context.fill(x1, y1, x2, y1 + 1, color);
			context.fill(x1, y2 - 1, x2, y2, color);
			context.fill(x1, y1 + 1, x1 + 1, y2 - 1, color);
			context.fill(x2 - 1, y1 + 1, x2, y2 - 1, color);
		}

		if (healthFraction >= 0.0F) {
			float fraction = Math.max(0.0F, Math.min(1.0F, healthFraction));
			int barX = Math.max(2, x1 - 5);
			int barHeight = y2 - y1;
			context.fill(barX - 1, y1 - 1, barX + 3, y2 + 1, 0xC80E0F11);
			int filled = Math.round(barHeight * fraction);
			if (filled > 0) {
				context.fill(barX, y2 - filled, barX + 2, y2, lerpColor(0xFFFF5A5A, 0xFF5CE07A, fraction));
			}
		}

		if (label != null && !label.isEmpty()) {
			TextRenderer textRenderer = MinecraftClient.getInstance().textRenderer;
			int labelWidth = textRenderer.getWidth(label);
			int labelX = (x1 + x2) / 2 - labelWidth / 2;
			labelX = Math.max(2, Math.min(Math.max(2, screenWidth - labelWidth - 2), labelX));
			int labelY = Math.max(2, y1 - textRenderer.fontHeight - 4);
			context.fill(labelX - 3, labelY - 2, labelX + labelWidth + 3, labelY + textRenderer.fontHeight + 2, 0xB80E0F11);
			context.drawText(textRenderer, label, labelX, labelY, 0xFFF2F3F5, false);
		}
	}

	/**
	 * Draws a thin line between two scaled screen positions using 1px fills.
	 */
	public static void drawLine(DrawContext context, int x1, int y1, int x2, int y2, int color) {
		int dx = x2 - x1;
		int dy = y2 - y1;
		int steps = Math.max(Math.abs(dx), Math.abs(dy));
		if (steps <= 0) {
			context.fill(x1, y1, x1 + 1, y1 + 1, color);
			return;
		}
		if (steps > 400) {
			return;
		}
		for (int i = 0; i <= steps; i++) {
			int x = x1 + Math.round((float) dx * i / steps);
			int y = y1 + Math.round((float) dy * i / steps);
			context.fill(x, y, x + 1, y + 1, color);
		}
	}

	/**
	 * Draws the projected flight path of a projectile for the next {@code ticks} ticks.
	 */
	public static void drawTrajectory(DrawContext context, Entity entity, float tickProgress, int ticks, int color) {
		Vec3d lerped = entity.getLerpedPos(tickProgress);
		Vec3d velocity = entity.getVelocity();
		if (velocity.lengthSquared() < 1e-6) {
			return;
		}
		boolean hasPrevious = false;
		int prevX = 0;
		int prevY = 0;
		for (int i = 1; i <= ticks; i++) {
			double x = lerped.x + velocity.x * i;
			double y = lerped.y + velocity.y * i;
			double z = lerped.z + velocity.z * i;
			if (!RenderMatrices.project(x, y, z, POINT)) {
				hasPrevious = false;
				continue;
			}
			int px = Math.round(POINT.x);
			int py = Math.round(POINT.y);
			if (hasPrevious) {
				drawLine(context, prevX, prevY, px, py, color);
			}
			prevX = px;
			prevY = py;
			hasPrevious = true;
		}
	}

	public static int withAlpha(int color, float alpha) {
		int a = Math.max(0, Math.min(255, Math.round(alpha * 255.0F)));
		return (color & 0x00FFFFFF) | (a << 24);
	}

	public static int lerpColor(int from, int to, float t) {
		float clamped = Math.max(0.0F, Math.min(1.0F, t));
		int r = Math.round(((from >> 16) & 0xFF) + (((to >> 16) & 0xFF) - ((from >> 16) & 0xFF)) * clamped);
		int g = Math.round(((from >> 8) & 0xFF) + (((to >> 8) & 0xFF) - ((from >> 8) & 0xFF)) * clamped);
		int b = Math.round((from & 0xFF) + ((to & 0xFF) - (from & 0xFF)) * clamped);
		return 0xFF000000 | (r << 16) | (g << 8) | b;
	}
}
