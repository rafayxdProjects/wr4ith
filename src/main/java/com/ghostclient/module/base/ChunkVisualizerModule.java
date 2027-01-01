package com.ghostclient.module.base;

import com.ghostclient.event.Render2DEvent;
import com.ghostclient.keybind.Keybind;
import com.ghostclient.module.Category;
import com.ghostclient.module.CompatStatus;
import com.ghostclient.module.Module;
import com.ghostclient.render.EspRenderer;
import com.ghostclient.render.RenderMatrices;
import com.ghostclient.setting.NumberSetting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.ClientPlayerEntity;
import org.joml.Vector3f;

/** Draws the chunk borders around you at your feet level. */
public final class ChunkVisualizerModule extends Module {
	private static final int COLOR = 0xAA6FB7FF;

	private final NumberSetting radius = addSetting(
			new NumberSetting("radius", "Radius (chunks)", 2.0, 1.0, 4.0, 1.0));

	private final Vector3f a = new Vector3f();
	private final Vector3f b = new Vector3f();

	public ChunkVisualizerModule() {
		super("chunk_visualizer", "ChunkVisualizer", "Draws the chunk borders around you at your feet level.",
				Category.BASE_FINDING, Keybind.NONE, CompatStatus.UNTESTED);
	}

	@Override
	public void onRender2D(Render2DEvent event) {
		if (!RenderMatrices.isReady()) {
			return;
		}
		MinecraftClient client = MinecraftClient.getInstance();
		ClientPlayerEntity player = client.player;
		if (player == null || client.world == null) {
			return;
		}
		DrawContext context = event.context();
		int centerChunkX = player.getBlockX() >> 4;
		int centerChunkZ = player.getBlockZ() >> 4;
		int r = (int) Math.round(radius.getValue());
		double y = player.getY();
		for (int cx = centerChunkX - r; cx <= centerChunkX + r; cx++) {
			for (int cz = centerChunkZ - r; cz <= centerChunkZ + r; cz++) {
				double x1 = cx * 16.0;
				double z1 = cz * 16.0;
				double x2 = x1 + 16.0;
				double z2 = z1 + 16.0;
				drawSegment(context, x1, y, z1, x2, y, z1);
				drawSegment(context, x1, y, z2, x2, y, z2);
				drawSegment(context, x1, y, z1, x1, y, z2);
				drawSegment(context, x2, y, z1, x2, y, z2);
			}
		}
	}

	private void drawSegment(DrawContext context, double x1, double y1, double z1, double x2, double y2, double z2) {
		if (!RenderMatrices.project(x1, y1, z1, a) || !RenderMatrices.project(x2, y2, z2, b)) {
			return;
		}
		EspRenderer.drawLine(context, Math.round(a.x), Math.round(a.y), Math.round(b.x), Math.round(b.y), COLOR);
	}
}
