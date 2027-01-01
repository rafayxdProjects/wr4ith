package com.ghostclient.module.base;

import com.ghostclient.event.Render2DEvent;
import com.ghostclient.keybind.Keybind;
import com.ghostclient.module.Category;
import com.ghostclient.module.CompatStatus;
import com.ghostclient.module.Module;
import com.ghostclient.render.EspRenderer;
import com.ghostclient.render.RenderMatrices;
import com.ghostclient.setting.BoolSetting;
import com.ghostclient.setting.ModeSetting;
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
import net.minecraft.world.chunk.ChunkSection;
import net.minecraft.world.chunk.ChunkStatus;
import net.minecraft.world.chunk.WorldChunk;
import org.joml.Vector3f;

/**
 * Finds loaded chunks that contain a chosen block (ancient debris, diamond ore, emerald
 * ore or a spawner) and marks those chunks with a gold box. It reads only chunks the
 * client already has loaded and never queries the server or a seed.
 */
public final class ChunkFinderModule extends Module {
	private static final int COLOR = 0xFFFFC857;
	private static final long RESCAN_DELAY_NANOS = 1_000_000_000L;
	private static final int MAX_FOUND = 128;
	private static final String MODE_ANCIENT = "Ancient Debris";
	private static final String MODE_DIAMOND = "Diamond Ore";
	private static final String MODE_EMERALD = "Emerald Ore";
	private static final String MODE_SPAWNER = "Spawner";

	private record FoundChunk(int chunkX, int chunkZ, int count, int minY, int maxY, String kind) {
	}

	private final ModeSetting mode = addSetting(
			new ModeSetting("mode", "Find Block", MODE_ANCIENT, MODE_ANCIENT, MODE_DIAMOND, MODE_EMERALD, MODE_SPAWNER));
	private final NumberSetting range = addSetting(
			new NumberSetting("range", "Scan Range", 48.0, 16.0, 128.0, 16.0));
	private final NumberSetting visualRange = addSetting(
			new NumberSetting("visual_range", "Visual Range", 64.0, 16.0, 160.0, 16.0));
	private final BoolSetting fill = addSetting(
			new BoolSetting("fill", "Fill Box", true));
	private final BoolSetting labels = addSetting(
			new BoolSetting("labels", "Show Labels", true));
	private final BoolSetting tracers = addSetting(
			new BoolSetting("tracers", "Tracers", false));

	private final Map<Long, FoundChunk> found = new HashMap<>();
	private final Map<Long, FoundChunk> pending = new HashMap<>();
	private final List<int[]> chunkQueue = new ArrayList<>();
	private final Vector3f point = new Vector3f();
	private int cursor;
	private long nextScanNanos;

	public ChunkFinderModule() {
		super("chunk_finder", "ChunkFinder", "Finds loaded chunks that contain a chosen block.",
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
		String selected = mode.getValue();
		int count = 0;
		int minY = Integer.MAX_VALUE;
		int maxY = Integer.MIN_VALUE;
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
						if (state.isAir() || !matches(state.getBlock(), selected)) {
							continue;
						}
						count++;
						int worldY = sectionY + y;
						minY = Math.min(minY, worldY);
						maxY = Math.max(maxY, worldY);
					}
				}
			}
		}
		if (count > 0) {
			pending.put(ChunkPos.toLong(chunkX, chunkZ),
					new FoundChunk(chunkX, chunkZ, count, minY, maxY, selected));
		}
	}

	private static boolean matches(Block block, String selected) {
		return switch (selected) {
			case MODE_DIAMOND -> block == Blocks.DIAMOND_ORE || block == Blocks.DEEPSLATE_DIAMOND_ORE;
			case MODE_EMERALD -> block == Blocks.EMERALD_ORE || block == Blocks.DEEPSLATE_EMERALD_ORE;
			case MODE_SPAWNER -> block == Blocks.SPAWNER || block == Blocks.TRIAL_SPAWNER;
			default -> block == Blocks.ANCIENT_DEBRIS;
		};
	}

	@Override
	public void onRender2D(Render2DEvent event) {
		if (found.isEmpty() || !RenderMatrices.isReady() || event.context() == null) {
			return;
		}
		MinecraftClient client = MinecraftClient.getInstance();
		ClientPlayerEntity player = client.player;
		if (player == null || client.world == null) {
			return;
		}
		DrawContext context = event.context();
		double maxRangeSq = visualRange.getValue() * visualRange.getValue();
		int originX = client.getWindow().getScaledWidth() / 2;
		int originY = client.getWindow().getScaledHeight();
		for (FoundChunk entry : found.values()) {
			double centerX = entry.chunkX() * 16 + 8;
			double centerZ = entry.chunkZ() * 16 + 8;
			double centerY = (entry.minY() + entry.maxY()) * 0.5;
			double distanceSq = player.squaredDistanceTo(centerX, centerY, centerZ);
			if (distanceSq > maxRangeSq) {
				continue;
			}
			Box box = new Box(entry.chunkX() * 16.0, entry.minY() - 1.0, entry.chunkZ() * 16.0,
					entry.chunkX() * 16.0 + 16.0, entry.maxY() + 2.0, entry.chunkZ() * 16.0 + 16.0);
			String label = null;
			if (labels.getValue()) {
				label = String.format(Locale.ROOT, "%s x%d  %.0fm", entry.kind(), entry.count(),
						Math.sqrt(distanceSq));
			}
			EspRenderer.drawBox(context, box, COLOR, fill.getValue(), label, -1.0F);
			if (tracers.getValue() && RenderMatrices.project(centerX, centerY, centerZ, point)) {
				EspRenderer.drawLine(context, originX, originY, Math.round(point.x), Math.round(point.y), 0xCCFFC857);
			}
		}
	}
}
