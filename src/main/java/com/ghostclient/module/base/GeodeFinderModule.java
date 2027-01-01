package com.ghostclient.module.base;

import com.ghostclient.event.Render2DEvent;
import com.ghostclient.keybind.Keybind;
import com.ghostclient.module.Category;
import com.ghostclient.module.CompatStatus;
import com.ghostclient.module.Module;
import com.ghostclient.render.EspRenderer;
import com.ghostclient.render.RenderMatrices;
import com.ghostclient.setting.BoolSetting;
import com.ghostclient.setting.NumberSetting;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.chunk.ChunkSection;
import net.minecraft.world.chunk.ChunkStatus;
import net.minecraft.world.chunk.WorldChunk;
import org.joml.Vector3f;

/**
 * Finds amethyst geodes in loaded chunks and shows them with a purple overlay.
 *
 * Geodes form from the world seed; amethyst buds grow by random ticks. The growth stage
 * shown here is evidence of activity in a chunk, not proof that a player is nearby.
 * The scan is limited to chunks the client already has loaded and never queries a server.
 */
public final class GeodeFinderModule extends Module {
	private static final int PURPLE = 0xFFB36BFF;
	private static final long RESCAN_DELAY_NANOS = 1_000_000_000L;
	private static final int MAX_FOUND = 128;

	private record GeodeChunk(int chunkX, int chunkZ, int count, int minY, int maxY, String stage) {
	}

	private final NumberSetting range = addSetting(
			new NumberSetting("range", "Scan Range", 48.0, 16.0, 128.0, 16.0));
	private final NumberSetting visualRange = addSetting(
			new NumberSetting("visual_range", "Visual Range", 64.0, 16.0, 160.0, 16.0));
	private final BoolSetting fill = addSetting(
			new BoolSetting("fill", "Purple Highlight", true));
	private final BoolSetting chunkBorders = addSetting(
			new BoolSetting("chunk_borders", "Chunk Borders", false));
	private final BoolSetting tracers = addSetting(
			new BoolSetting("tracers", "Tracers", true));
	private final BoolSetting labels = addSetting(
			new BoolSetting("labels", "Show Growth Stage", true));
	private final BoolSetting distance = addSetting(
			new BoolSetting("distance", "Show Distance", true));

	private final Map<Long, GeodeChunk> found = new HashMap<>();
	private final Map<Long, GeodeChunk> pending = new HashMap<>();
	private final List<int[]> chunkQueue = new ArrayList<>();
	private final Vector3f point = new Vector3f();
	private int cursor;
	private long nextScanNanos;

	public GeodeFinderModule() {
		super("geode_finder", "GeodeFinder",
				"Finds amethyst geodes in loaded chunks with a purple highlight. Buds do not prove player activity.",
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
		found.clear();
		pending.clear();
		chunkQueue.clear();
		cursor = 0;
		nextScanNanos = 0L;
	}

	@Override
	public void onTick(MinecraftClient client) {
		ClientWorld world = client.world;
		ClientPlayerEntity player = client.player;
		if (world == null || player == null) {
			return;
		}
		long now = System.nanoTime();
		if (chunkQueue.isEmpty()) {
			if (now < nextScanNanos) {
				return;
			}
			startScan(player);
			return;
		}
		if (cursor >= chunkQueue.size()) {
			found.clear();
			found.putAll(pending);
			pending.clear();
			chunkQueue.clear();
			cursor = 0;
			nextScanNanos = now + RESCAN_DELAY_NANOS;
			return;
		}
		int[] coords = chunkQueue.get(cursor++);
		scanChunk(world, coords[0], coords[1]);
		if (cursor >= chunkQueue.size()) {
			found.clear();
			found.putAll(pending);
			pending.clear();
			chunkQueue.clear();
			cursor = 0;
			nextScanNanos = now + RESCAN_DELAY_NANOS;
		}
	}

	private void startScan(ClientPlayerEntity player) {
		chunkQueue.clear();
		pending.clear();
		cursor = 0;
		int centerChunkX = player.getBlockX() >> 4;
		int centerChunkZ = player.getBlockZ() >> 4;
		int chunkRadius = (int) Math.ceil(range.getValue() / 16.0);
		for (int cx = centerChunkX - chunkRadius; cx <= centerChunkX + chunkRadius; cx++) {
			for (int cz = centerChunkZ - chunkRadius; cz <= centerChunkZ + chunkRadius; cz++) {
				double dx = cx * 16 + 8 - player.getX();
				double dz = cz * 16 + 8 - player.getZ();
				if (dx * dx + dz * dz <= (range.getValue() + 12.0) * (range.getValue() + 12.0)) {
					chunkQueue.add(new int[]{cx, cz});
				}
			}
		}
	}

	private void scanChunk(ClientWorld world, int chunkX, int chunkZ) {
		if (pending.size() >= MAX_FOUND) {
			return;
		}
		WorldChunk chunk = world.getChunkManager().getChunk(chunkX, chunkZ, ChunkStatus.FULL, false);
		if (chunk == null) {
			return;
		}
		int budding = 0;
		int cluster = 0;
		int large = 0;
		int medium = 0;
		int small = 0;
		int blocks = 0;
		int minY = Integer.MAX_VALUE;
		int maxY = Integer.MIN_VALUE;
		int baseX = chunkX << 4;
		int baseZ = chunkZ << 4;
		int bottomY = world.getBottomY();
		ChunkSection[] sections = chunk.getSectionArray();
		for (int index = 0; index < sections.length; index++) {
			ChunkSection section = sections[index];
			if (section == null || section.isEmpty()) {
				continue;
			}
			int sectionY = bottomY + index * 16;
			for (int y = 0; y < 16; y++) {
				for (int x = 0; x < 16; x++) {
					for (int z = 0; z < 16; z++) {
						BlockState state = section.getBlockState(x, y, z);
						if (state.isAir()) {
							continue;
						}
						Block block = state.getBlock();
						String kind = classify(block);
						if (kind == null) {
							continue;
						}
						switch (kind) {
							case "budding" -> budding++;
							case "cluster" -> cluster++;
							case "large" -> large++;
							case "medium" -> medium++;
							case "small" -> small++;
							default -> blocks++;
						}
						int worldY = sectionY + y;
						minY = Math.min(minY, worldY);
						maxY = Math.max(maxY, worldY);
					}
				}
			}
		}
		int count = budding + cluster + large + medium + small + blocks;
		if (count == 0) {
			return;
		}
		String stage;
		if (cluster > 0) {
			stage = "Mature cluster";
		} else if (large > 0) {
			stage = "Large buds";
		} else if (medium > 0) {
			stage = "Medium buds";
		} else if (small > 0) {
			stage = "Small buds";
		} else if (budding > 0) {
			stage = "Budding only";
		} else {
			stage = "Amethyst blocks";
		}
		pending.put(ChunkPos.toLong(chunkX, chunkZ),
				new GeodeChunk(chunkX, chunkZ, count, minY, maxY, stage));
	}

	private static String classify(Block block) {
		if (block == Blocks.BUDDING_AMETHYST) {
			return "budding";
		}
		if (block == Blocks.AMETHYST_CLUSTER) {
			return "cluster";
		}
		if (block == Blocks.LARGE_AMETHYST_BUD) {
			return "large";
		}
		if (block == Blocks.MEDIUM_AMETHYST_BUD) {
			return "medium";
		}
		if (block == Blocks.SMALL_AMETHYST_BUD) {
			return "small";
		}
		if (block == Blocks.AMETHYST_BLOCK) {
			return "blocks";
		}
		return null;
	}

	@Override
	public void onRender2D(Render2DEvent event) {
		if (found.isEmpty() || !RenderMatrices.isReady()) {
			return;
		}
		MinecraftClient client = MinecraftClient.getInstance();
		ClientPlayerEntity player = client.player;
		if (player == null || client.world == null) {
			return;
		}
		DrawContext context = event.context();
		double maxRangeSq = visualRange.getValue() * visualRange.getValue();
		double bottom = client.getWindow().getScaledHeight();
		int originX = client.getWindow().getScaledWidth() / 2;
		for (GeodeChunk geode : found.values()) {
			double centerX = geode.chunkX() * 16 + 8;
			double centerZ = geode.chunkZ() * 16 + 8;
			double centerY = (geode.minY() + geode.maxY()) * 0.5;
			double distanceSq = player.squaredDistanceTo(centerX, centerY, centerZ);
			if (distanceSq > maxRangeSq) {
				continue;
			}
			Box box = new Box(geode.chunkX() * 16.0, geode.minY() - 1.0, geode.chunkZ() * 16.0,
					geode.chunkX() * 16.0 + 16.0, geode.maxY() + 2.0, geode.chunkZ() * 16.0 + 16.0);
			String label = null;
			if (labels.getValue()) {
				label = geode.stage();
				if (distance.getValue()) {
					label = label + " " + String.format(Locale.ROOT, "%.0fm", Math.sqrt(distanceSq));
				}
			}
			EspRenderer.drawBox(context, box, PURPLE, fill.getValue(), label, -1.0F);
			if (chunkBorders.getValue()) {
				drawChunkBorders(context, geode);
			}
			if (tracers.getValue() && RenderMatrices.project(centerX, centerY, centerZ, point)) {
				EspRenderer.drawLine(context, originX, (int) Math.round(bottom), Math.round(point.x),
						Math.round(point.y), 0xCCB36BFF);
			}
		}
	}

	private void drawChunkBorders(DrawContext context, GeodeChunk geode) {
		double x1 = geode.chunkX() * 16.0;
		double z1 = geode.chunkZ() * 16.0;
		double x2 = x1 + 16.0;
		double z2 = z1 + 16.0;
		double yLow = geode.minY() - 2.0;
		double yHigh = geode.maxY() + 3.0;
		drawVerticalLine(context, x1, z1, yLow, yHigh);
		drawVerticalLine(context, x2, z1, yLow, yHigh);
		drawVerticalLine(context, x1, z2, yLow, yHigh);
		drawVerticalLine(context, x2, z2, yLow, yHigh);
	}

	private void drawVerticalLine(DrawContext context, double x, double z, double yLow, double yHigh) {
		Vector3f low = new Vector3f();
		Vector3f high = new Vector3f();
		if (!RenderMatrices.project(x, yLow, z, low) || !RenderMatrices.project(x, yHigh, z, high)) {
			return;
		}
		EspRenderer.drawLine(context, Math.round(low.x), Math.round(low.y), Math.round(high.x),
				Math.round(high.y), PURPLE);
	}
}
