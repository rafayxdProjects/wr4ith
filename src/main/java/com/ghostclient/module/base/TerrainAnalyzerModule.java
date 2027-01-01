package com.ghostclient.module.base;

import com.ghostclient.event.Render2DEvent;
import com.ghostclient.gui.GuiTheme;
import com.ghostclient.keybind.Keybind;
import com.ghostclient.module.Category;
import com.ghostclient.module.CompatStatus;
import com.ghostclient.module.Module;
import com.ghostclient.render.RenderMatrices;
import com.ghostclient.setting.BoolSetting;
import com.ghostclient.setting.NumberSetting;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.block.Blocks;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.util.Window;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.Heightmap;
import net.minecraft.world.chunk.ChunkStatus;

/**
 * Samples the surface height in loaded chunks around you and shows a small terrain
 * report: flat, rolling, hilly, mountain or water, height range, flat share and water
 * share. It only reads loaded chunks and sends no packets.
 */
public final class TerrainAnalyzerModule extends Module {
	private final NumberSetting range = addSetting(
			new NumberSetting("range", "Range (chunks)", 2.0, 1.0, 4.0, 1.0));
	private final BoolSetting overlay = addSetting(
			new BoolSetting("overlay", "Show Overlay", true));

	private String terrainClass = "--";
	private int minY;
	private int maxY;
	private int avgY;
	private int flatPercent;
	private int waterPercent;
	private int samples;
	private int rescanTicks;
	private int lastCenterX;
	private int lastCenterZ;
	private boolean hasCenter;

	public TerrainAnalyzerModule() {
		super("terrain_analyzer", "TerrainAnalyzer", "Analyzes nearby terrain height, flatness and water.",
				Category.BASE_FINDING, Keybind.NONE, CompatStatus.UNTESTED);
	}

	@Override
	protected void onEnabled() {
		reset();
	}

	@Override
	protected void onDisabled() {
		reset();
	}

	@Override
	public void onWorldChange(ClientWorld world) {
		reset();
	}

	private void reset() {
		terrainClass = "--";
		minY = 0;
		maxY = 0;
		avgY = 0;
		flatPercent = 0;
		waterPercent = 0;
		samples = 0;
		rescanTicks = 0;
		hasCenter = false;
	}

	@Override
	public void onTick(MinecraftClient client) {
		ClientWorld world = client.world;
		ClientPlayerEntity player = client.player;
		if (world == null || player == null) {
			return;
		}
		int centerX = player.getBlockX() >> 4;
		int centerZ = player.getBlockZ() >> 4;
		boolean moved = !hasCenter || Math.abs(centerX - lastCenterX) > 1 || Math.abs(centerZ - lastCenterZ) > 1;
		rescanTicks++;
		if (!moved && rescanTicks < 20) {
			return;
		}
		rescanTicks = 0;
		lastCenterX = centerX;
		lastCenterZ = centerZ;
		hasCenter = true;
		analyze(world, centerX, centerZ);
	}

	private void analyze(ClientWorld world, int centerX, int centerZ) {
		int radius = Math.max(1, (int) Math.round(range.getValue()));
		List<Integer> heights = new ArrayList<>();
		int water = 0;
		for (int cx = centerX - radius; cx <= centerX + radius; cx++) {
			for (int cz = centerZ - radius; cz <= centerZ + radius; cz++) {
				if (world.getChunkManager().getChunk(cx, cz, ChunkStatus.FULL, false) == null) {
					continue;
				}
				int baseX = cx << 4;
				int baseZ = cz << 4;
				for (int x = 0; x < 16; x += 4) {
					for (int z = 0; z < 16; z += 4) {
						int wx = baseX + x + 2;
						int wz = baseZ + z + 2;
						int height = world.getTopY(Heightmap.Type.MOTION_BLOCKING, wx, wz);
						if (height <= world.getBottomY()) {
							continue;
						}
						heights.add(height);
						if (world.getBlockState(new BlockPos(wx, height - 1, wz)).isOf(Blocks.WATER)) {
							water++;
						}
					}
				}
			}
		}
		samples = heights.size();
		if (samples == 0) {
			terrainClass = "--";
			return;
		}
		int sum = 0;
		int min = Integer.MAX_VALUE;
		int max = Integer.MIN_VALUE;
		for (int height : heights) {
			sum += height;
			min = Math.min(min, height);
			max = Math.max(max, height);
		}
		minY = min;
		maxY = max;
		avgY = Math.round((float) sum / samples);
		int flat = 0;
		for (int height : heights) {
			if (Math.abs(height - avgY) <= 1) {
				flat++;
			}
		}
		flatPercent = Math.round(flat * 100.0F / samples);
		waterPercent = Math.round(water * 100.0F / samples);
		int heightRange = max - min;
		if (waterPercent >= 60) {
			terrainClass = "Water";
		} else if (heightRange <= 2) {
			terrainClass = "Flat";
		} else if (heightRange <= 6) {
			terrainClass = "Rolling";
		} else if (heightRange <= 14) {
			terrainClass = "Hilly";
		} else {
			terrainClass = "Mountain";
		}
	}

	@Override
	public void onRender2D(Render2DEvent event) {
		if (!overlay.getValue() || samples == 0 || !RenderMatrices.isReady() || event.context() == null) {
			return;
		}
		MinecraftClient client = MinecraftClient.getInstance();
		if (client == null || client.player == null || client.world == null) {
			return;
		}
		TextRenderer tr = client.textRenderer;
		DrawContext context = event.context();
		String[][] rows = {
				{"Class", terrainClass},
				{"Height", avgY + " (" + minY + "-" + maxY + ")"},
				{"Flat", flatPercent + "%"},
				{"Water", waterPercent + "%"},
				{"Samples", String.valueOf(samples)}
		};
		int labelWidth = 0;
		int valueWidth = 0;
		for (String[] row : rows) {
			labelWidth = Math.max(labelWidth, tr.getWidth(row[0]));
			valueWidth = Math.max(valueWidth, tr.getWidth(row[1]));
		}
		int width = Math.max(104, labelWidth + 8 + valueWidth + 18);
		int height = 16 + rows.length * 10 + 5;
		Window window = client.getWindow();
		int x = Math.max(4, window.getScaledWidth() - width - 8);
		int y = 8;
		GuiTheme.roundedBox(context, x, y, width, height, 6,
				GuiTheme.alpha(GuiTheme.PANEL_BG, 0.88F), GuiTheme.alpha(GuiTheme.PANEL_BORDER, 0.9F));
		context.drawText(tr, "Terrain", x + 8, y + 5, GuiTheme.ACCENT, false);
		int lineY = y + 17;
		for (String[] row : rows) {
			context.drawText(tr, row[0], x + 8, lineY, GuiTheme.TEXT_DIM, false);
			int valueX = x + width - 8 - tr.getWidth(row[1]);
			int labelEnd = x + 8 + tr.getWidth(row[0]) + 6;
			if (valueX < labelEnd) {
				valueX = labelEnd;
			}
			context.drawText(tr, row[1], valueX, lineY, GuiTheme.TEXT, false);
			lineY += 10;
		}
	}

}
