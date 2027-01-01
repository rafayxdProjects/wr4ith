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
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.structure.StructureStart;
import net.minecraft.util.math.BlockBox;
import net.minecraft.util.math.Box;
import net.minecraft.world.chunk.ChunkStatus;
import net.minecraft.world.chunk.WorldChunk;
import net.minecraft.world.gen.structure.Structure;

/**
 * Lists the structure starts that the client received for loaded chunks near you and
 * draws their bounding boxes. It uses only client-side chunk data.
 */
public final class StructureFinderModule extends Module {
	private static final int COLOR = 0xFF6FB7FF;
	private static final long RESCAN_DELAY_NANOS = 1_500_000_000L;
	private static final int MAX_FOUND = 64;

	private record StructureSpot(int chunkX, int chunkZ, String name, Box box) {
	}

	private final NumberSetting range = addSetting(
			new NumberSetting("range", "Scan Range", 128.0, 64.0, 256.0, 32.0));
	private final BoolSetting fill = addSetting(
			new BoolSetting("fill", "Fill Boxes", false));
	private final BoolSetting labels = addSetting(
			new BoolSetting("labels", "Show Labels", true));
	private final BoolSetting tracers = addSetting(
			new BoolSetting("tracers", "Tracers", false));

	private final Map<Long, StructureSpot> found = new HashMap<>();
	private final Map<Long, StructureSpot> pending = new HashMap<>();
	private final List<int[]> chunkQueue = new ArrayList<>();
	private int cursor;
	private long nextScanNanos;

	public StructureFinderModule() {
		super("structure_finder", "StructureFinder",
				"Shows structure starts in loaded chunks. It relies on chunk data the client already has.",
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
			finishScan(now);
			return;
		}
		int[] coords = chunkQueue.get(cursor++);
		scanChunk(world, coords[0], coords[1]);
		if (cursor >= chunkQueue.size()) {
			finishScan(now);
		}
	}

	private void finishScan(long now) {
		found.clear();
		found.putAll(pending);
		pending.clear();
		chunkQueue.clear();
		cursor = 0;
		nextScanNanos = now + RESCAN_DELAY_NANOS;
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
				chunkQueue.add(new int[]{cx, cz});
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
		Map<Structure, StructureStart> starts = chunk.getStructureStarts();
		if (starts == null || starts.isEmpty()) {
			return;
		}
		for (Map.Entry<Structure, StructureStart> entry : starts.entrySet()) {
			StructureStart start = entry.getValue();
			if (start == null || start == StructureStart.DEFAULT) {
				continue;
			}
			BlockBox box = start.getBoundingBox();
			if (box == null) {
				continue;
			}
			Box bounds = new Box(box.getMinX(), box.getMinY(), box.getMinZ(),
					box.getMaxX() + 1.0, box.getMaxY() + 1.0, box.getMaxZ() + 1.0);
			String name = structureName(entry.getKey());
			pending.put(((long) chunkX << 32) ^ (chunkZ & 0xffffffffL),
					new StructureSpot(chunkX, chunkZ, name, bounds));
			if (pending.size() >= MAX_FOUND) {
				return;
			}
		}
	}

	private static String structureName(Structure structure) {
		if (structure == null) {
			return "Structure";
		}
		String simple = structure.getClass().getSimpleName();
		if (simple.endsWith("Structure")) {
			simple = simple.substring(0, simple.length() - "Structure".length());
		}
		if (simple.isEmpty()) {
			return "Structure";
		}
		StringBuilder builder = new StringBuilder(simple.length() + 4);
		for (int i = 0; i < simple.length(); i++) {
			char c = simple.charAt(i);
			if (i > 0 && Character.isUpperCase(c) && !Character.isUpperCase(simple.charAt(i - 1))) {
				builder.append(' ');
			}
			builder.append(c);
		}
		return builder.toString();
	}

	@Override
	public void onRender2D(Render2DEvent event) {
		if (found.isEmpty() || !RenderMatrices.isReady()) {
			return;
		}
		MinecraftClient client = MinecraftClient.getInstance();
		ClientPlayerEntity player = client.player;
		if (player == null) {
			return;
		}
		DrawContext context = event.context();
		double maxRangeSq = range.getValue() * range.getValue();
		int originX = client.getWindow().getScaledWidth() / 2;
		int originY = client.getWindow().getScaledHeight();
		for (StructureSpot spot : found.values()) {
			Box box = spot.box();
			double centerX = (box.minX + box.maxX) * 0.5;
			double centerY = (box.minY + box.maxY) * 0.5;
			double centerZ = (box.minZ + box.maxZ) * 0.5;
			double distanceSq = player.squaredDistanceTo(centerX, centerY, centerZ);
			if (distanceSq > maxRangeSq) {
				continue;
			}
			String label = labels.getValue()
					? spot.name() + String.format(Locale.ROOT, " %.0fm", Math.sqrt(distanceSq))
					: null;
			EspRenderer.drawBox(context, box, COLOR, fill.getValue(), label, -1.0F);
			if (tracers.getValue()) {
				int x = (int) Math.round(centerX);
				int y = (int) Math.round(centerY);
				int z = (int) Math.round(centerZ);
				org.joml.Vector3f point = new org.joml.Vector3f();
				if (RenderMatrices.project(x, y, z, point)) {
					EspRenderer.drawLine(context, originX, originY, Math.round(point.x), Math.round(point.y), COLOR);
				}
			}
		}
	}
}
