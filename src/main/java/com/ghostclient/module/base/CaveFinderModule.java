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
import java.util.List;
import java.util.Locale;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.world.Heightmap;
import net.minecraft.world.chunk.ChunkStatus;
import org.joml.Vector3f;

/**
 * Finds cave openings in loaded chunks: underground air with a solid roof and a solid
 * floor. It samples a few columns per chunk and marks each find with a teal box and an
 * optional label and tracer. It uses only loaded chunks.
 */
public final class CaveFinderModule extends Module {
	private static final int COLOR = 0xFF55D6BE;
	private static final long RESCAN_DELAY_NANOS = 1_000_000_000L;
	private static final int MAX_FOUND = 128;

	private record CavePoint(int chunkX, int chunkZ, double x, double y, double z) {
	}

	private final NumberSetting range = addSetting(
			new NumberSetting("range", "Scan Range", 48.0, 16.0, 128.0, 16.0));
	private final NumberSetting minHeight = addSetting(
			new NumberSetting("min_height", "Min Cave Height", 2.0, 2.0, 6.0, 1.0));
	private final NumberSetting maxDepth = addSetting(
			new NumberSetting("max_depth", "Max Depth", 32.0, 8.0, 64.0, 8.0));
	private final BoolSetting labels = addSetting(
			new BoolSetting("labels", "Show Labels", true));
	private final BoolSetting tracers = addSetting(
			new BoolSetting("tracers", "Tracers", false));

	private final List<CavePoint> found = new ArrayList<>();
	private final List<CavePoint> pending = new ArrayList<>();
	private final List<int[]> chunkQueue = new ArrayList<>();
	private final Vector3f point = new Vector3f();
	private int cursor;
	private long nextScanNanos;

	public CaveFinderModule() {
		super("cave_finder", "CaveFinder", "Finds cave openings in loaded chunks.",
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
			found.addAll(pending);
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
		if (world.getChunkManager().getChunk(chunkX, chunkZ, ChunkStatus.FULL, false) == null) {
			return;
		}
		int baseX = chunkX << 4;
		int baseZ = chunkZ << 4;
		int height = Math.max(2, (int) Math.round(minHeight.getValue()));
		int depth = Math.max(4, (int) Math.round(maxDepth.getValue()));
		int bottom = world.getBottomY() + 1;
		for (int sampleX = 0; sampleX < 16; sampleX += 5) {
			for (int sampleZ = 0; sampleZ < 16; sampleZ += 5) {
				int x = baseX + sampleX;
				int z = baseZ + sampleZ;
				int top = world.getTopY(Heightmap.Type.MOTION_BLOCKING, x, z);
				int highest = top - 4;
				int lowest = Math.max(bottom, highest - depth);
				for (int y = highest; y >= lowest; y--) {
					BlockPos pos = new BlockPos(x, y, z);
					if (!world.getBlockState(pos).isAir()) {
						continue;
					}
					boolean tallEnough = true;
					for (int k = 1; k < height; k++) {
						if (!world.getBlockState(pos.up(k)).isAir()) {
							tallEnough = false;
							break;
						}
					}
					if (!tallEnough) {
						continue;
					}
					if (!world.getBlockState(pos.up(height)).isOpaqueFullCube()
							|| !world.getBlockState(pos.down()).isOpaqueFullCube()) {
						continue;
					}
					pending.add(new CavePoint(chunkX, chunkZ, x + 0.5, y, z + 0.5));
					if (pending.size() >= MAX_FOUND) {
						return;
					}
					break;
				}
			}
		}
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
		double maxRangeSq = (range.getValue() + 16.0) * (range.getValue() + 16.0);
		int originX = client.getWindow().getScaledWidth() / 2;
		int originY = client.getWindow().getScaledHeight();
		for (CavePoint cave : found) {
			double distanceSq = player.squaredDistanceTo(cave.x(), cave.y(), cave.z());
			if (distanceSq > maxRangeSq) {
				continue;
			}
			Box box = new Box(cave.x() - 0.5, cave.y() - 0.5, cave.z() - 0.5,
					cave.x() + 0.5, cave.y() + 1.0, cave.z() + 0.5);
			String label = labels.getValue()
					? String.format(Locale.ROOT, "Cave %.0fm", Math.sqrt(distanceSq))
					: null;
			EspRenderer.drawBox(context, box, COLOR, true, label, -1.0F);
			if (tracers.getValue() && RenderMatrices.project(cave.x(), cave.y(), cave.z(), point)) {
				EspRenderer.drawLine(context, originX, originY, Math.round(point.x), Math.round(point.y), 0xCC55D6BE);
			}
		}
	}
}
