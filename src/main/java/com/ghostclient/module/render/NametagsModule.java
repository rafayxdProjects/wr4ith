package com.ghostclient.module.render;

import com.ghostclient.event.Render2DEvent;
import com.ghostclient.keybind.Keybind;
import com.ghostclient.module.Category;
import com.ghostclient.module.CompatStatus;
import com.ghostclient.module.Module;
import com.ghostclient.render.RenderMatrices;
import com.ghostclient.setting.BoolSetting;
import com.ghostclient.setting.NumberSetting;
import java.util.Locale;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.util.Window;
import net.minecraft.client.world.ClientWorld;
import org.joml.Vector3f;

/** Draws a custom name and health label above nearby players. */
public final class NametagsModule extends Module {
	private final NumberSetting range = addSetting(
			new NumberSetting("range", "Range", 64.0, 8.0, 128.0, 4.0));
	private final BoolSetting showHealth = addSetting(
			new BoolSetting("health", "Show Health", true));
	private final BoolSetting showDistance = addSetting(
			new BoolSetting("distance", "Show Distance", true));

	private final Vector3f point = new Vector3f();

	public NametagsModule() {
		super("nametags", "Nametags", "Draws custom name labels with health above players.",
				Category.RENDER, Keybind.NONE, CompatStatus.UNTESTED);
	}

	@Override
	public void onRender2D(Render2DEvent event) {
		MinecraftClient client = MinecraftClient.getInstance();
		ClientWorld world = client.world;
		ClientPlayerEntity player = client.player;
		if (world == null || player == null || !RenderMatrices.isReady()) {
			return;
		}
		DrawContext context = event.context();
		TextRenderer tr = client.textRenderer;
		Window window = client.getWindow();
		int screenWidth = window.getScaledWidth();
		int screenHeight = window.getScaledHeight();
		double maxRangeSq = range.getValue() * range.getValue();

		for (AbstractClientPlayerEntity other : world.getPlayers()) {
			if (other == player || other.isRemoved() || !other.isAlive() || other.isSpectator()) {
				continue;
			}
			double distanceSq = other.squaredDistanceTo(player);
			if (distanceSq > maxRangeSq) {
				continue;
			}
			if (!RenderMatrices.project(other.getX(), other.getBoundingBox().maxY + 0.45, other.getZ(), point)) {
				continue;
			}
			int px = Math.round(point.x);
			int py = Math.round(point.y);
			if (px < -100 || px > screenWidth + 100 || py < -50 || py > screenHeight + 50) {
				continue;
			}
			StringBuilder label = new StringBuilder(other.getName().getString());
			if (showHealth.getValue()) {
				label.append(" ").append(String.format(Locale.ROOT, "%.1f", other.getHealth()));
			}
			if (showDistance.getValue()) {
				label.append(" ").append(String.format(Locale.ROOT, "%.0fm", Math.sqrt(distanceSq)));
			}
			String text = label.toString();
			int textWidth = tr.getWidth(text);
			int x = px - textWidth / 2;
			int y = py - tr.fontHeight;
			context.fill(x - 3, y - 2, x + textWidth + 3, y + tr.fontHeight + 2, 0xB80E0F11);
			context.drawText(tr, text, x, y, 0xFFF2F4F8, false);
		}
	}
}
