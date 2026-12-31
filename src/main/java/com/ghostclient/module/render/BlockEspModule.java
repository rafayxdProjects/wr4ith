package com.ghostclient.module.render;

import com.ghostclient.event.Render2DEvent;
import com.ghostclient.keybind.Keybind;
import com.ghostclient.module.Category;
import com.ghostclient.module.Module;
import com.ghostclient.render.EspColors;
import com.ghostclient.render.EspRenderer;
import com.ghostclient.render.RenderMatrices;
import com.ghostclient.setting.BoolSetting;
import com.ghostclient.setting.ModeSetting;
import com.ghostclient.setting.NumberSetting;
import com.ghostclient.setting.StringSetting;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.registry.Registries;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.world.chunk.ChunkSection;
import net.minecraft.world.chunk.ChunkStatus;
import net.minecraft.world.chunk.WorldChunk;

/**
 * Scans nearby loaded chunks for selected blocks. Scanning is time-sliced (one chunk per
 * tick) and cached, so rendering only iterates the small match list.
 */
public final class BlockEspModule extends Module {
	private static final String DEFAULT_BLOCKS = "diamond_ore,deepslate_diamond_ore,emerald_ore,deepslate_emerald_ore,"
			+ "ancient_debris,gold_ore,deepslate_gold_ore,iron_ore,deepslate_iron_ore,nether_gold_ore,"
			+ "redstone_ore,deepslate_redstone_ore,lapis_ore,deepslate_lapis_ore,copper_ore,deepslate_copper_ore,"
			+ "coal_ore,deepslate_coal_ore,nether_quartz_ore";
	private static final Box BLOCK_BOX = new Box(0.12, 0.12, 0.12, 0.88, 0.88, 0.88);
	private static final int MAX_MATCHES = 1024;
	private static final long RESCAN_DELAY_NANOS = 500_000_000L;

	private final NumberSetting range = addSetting(
			new NumberSetting("range", "Range", 16.0, 4.0, 32.0, 4.0));
	private final StringSetting blocks = addSetting(
			new StringSetting("blocks", "Blocks", DEFAULT_BLOCKS, 400));
	private final ModeSetting color = addSetting(
			new ModeSetting("color", "Color", "Yellow", EspColors.PRESETS));
	private final BoolSetting fill = addSetting(
			new BoolSetting("fill", "Fill Boxes", true));
	private final BoolSetting labels = addSetting(
			new BoolSetting("labels", "Show Labels", false));

	private final List<BlockPos> matches = new ArrayList<>();
	private final List<BlockPos> pending = new ArrayList<>();
	private final List<int[]> pendingChunks = new ArrayList<>();
	private Set<Block> targetBlocks = Set.of();
	private String parsedBlocks;
	private int chunkCursor;
	private BlockPos scanCenter;
	private int scanRadius;
	private long nextScanNanos;

	public BlockEspModule() {
		super("block_esp", "Block ESP", "Finds selected blocks with cached, time-sliced scanning.", Category.RENDER, Keybind.NONE);
	}

	@Override
	protected void onEnabled() {
		resetCache();
	}

	@Override
	protected void onDisabled() {
		resetCache();
	}

	@Override
	public void onWorldChange(ClientWorld world) {
		resetCache();
	}

	private void resetCache() {
		matches.clear();
		pending.clear();
		pendingChunks.clear();
		chunkCursor = 0;
		scanCenter = null;
		nextScanNanos = 0L;
	}

	private void updateTargets() {
		String current = blocks.getValue();
		if (current.equals(parsedBlocks)) {
			return;
		}
		parsedBlocks = current;
		// A changed block list starts a clean scan; old pending results must not mix in.
		resetCache();
		Set<Block> resolved = new HashSet<>();
		String lower = current.toLowerCase(Locale.ROOT);
		for (String raw : lower.split("[,\\s]+")) {
			String token = raw.trim();
			if (token.isEmpty()) {
				continue;
			}
			Identifier id = token.contains(":")
					? Identifier.tryParse(token)
					: Identifier.tryParse("minecraft", token);
			if (id == null) {
				continue;
			}
			Block block = Registries.BLOCK.get(id);
			if (block != null && block != Blocks.AIR) {
				resolved.add(block);
			}
		}
		targetBlocks = resolved;
	}

	@Override
	public void onTick(MinecraftClient client) {
		ClientWorld world = client.world;
		ClientPlayerEntity player = client.player;
		if (world == null || player == null) {
			return;
		}
		updateTargets();
		if (targetBlocks.isEmpty()) {
			matches.clear();
			pendingChunks.clear();
			return;
		}
		long now = System.nanoTime();
		if (pendingChunks.isEmpty()) {
			if (now < nextScanNanos || chunkCursor > 0) {
				// A previous scan just finished; publish its results.
				if (chunkCursor > 0) {
					matches.clear();
					matches.addAll(pending);
					pending.clear();
					chunkCursor = 0;
					nextScanNanos = now + RESCAN_DELAY_NANOS;
				}
				return;
			}
			startScan(player);
			return;
		}
		if (chunkCursor >= pendingChunks.size()) {
			matches.clear();
			matches.addAll(pending);
			pending.clear();
			pendingChunks.clear();
			chunkCursor = 0;
			nextScanNanos = now + RESCAN_DELAY_NANOS;
			return;
		}
		int[] coords = pendingChunks.get(chunkCursor++);
		scanChunk(world, coords[0], coords[1]);
		if (chunkCursor >= pendingChunks.size()) {
			matches.clear();
			matches.addAll(pending);
			pending.clear();
			pendingChunks.clear();
			chunkCursor = 0;
			nextScanNanos = now + RESCAN_DELAY_NANOS;
		}
	}

	private void startScan(ClientPlayerEntity player) {
		scanCenter = player.getBlockPos();
		scanRadius = (int) Math.ceil(range.getValue());
		int chunkRadius = (int) Math.ceil(scanRadius / 16.0);
		int centerChunkX = scanCenter.getX() >> 4;
		int centerChunkZ = scanCenter.getZ() >> 4;
		pending.clear();
		pendingChunks.clear();
		chunkCursor = 0;
		for (int cx = centerChunkX - chunkRadius; cx <= centerChunkX + chunkRadius; cx++) {
			for (int cz = centerChunkZ - chunkRadius; cz <= centerChunkZ + chunkRadius; cz++) {
				pendingChunks.add(new int[]{cx, cz});
			}
		}
	}

	private void scanChunk(ClientWorld world, int chunkX, int chunkZ) {
		WorldChunk chunk = world.getChunkManager().getChunk(chunkX, chunkZ, ChunkStatus.FULL, false);
		if (chunk == null || pending.size() >= MAX_MATCHES) {
			return;
		}
		BlockPos center = scanCenter;
		if (center == null) {
			return;
		}
		int radius = scanRadius;
		int radiusSq = radius * radius;
		int minY = center.getY() - radius;
		int maxY = center.getY() + radius;
		int bottomY = world.getBottomY();
		int baseX = chunkX << 4;
		int baseZ = chunkZ << 4;

		// Skip chunks that cannot contain any point within range.
		int nearestX = Math.max(baseX, Math.min(baseX + 15, center.getX()));
		int nearestZ = Math.max(baseZ, Math.min(baseZ + 15, center.getZ()));
		int dxChunk = nearestX - center.getX();
		int dzChunk = nearestZ - center.getZ();
		if (dxChunk * dxChunk + dzChunk * dzChunk > radiusSq) {
			return;
		}

		ChunkSection[] sections = chunk.getSectionArray();
		for (int index = 0; index < sections.length; index++) {
			ChunkSection section = sections[index];
			if (section == null || section.isEmpty()) {
				continue;
			}
			int sectionY = bottomY + index * 16;
			if (sectionY + 15 < minY || sectionY > maxY) {
				continue;
			}
			for (int localY = 0; localY < 16; localY++) {
				int y = sectionY + localY;
				if (y < minY || y > maxY) {
					continue;
				}
				for (int localX = 0; localX < 16; localX++) {
					int x = baseX + localX;
					int dx = x - center.getX();
					if (dx * dx > radiusSq) {
						continue;
					}
					for (int localZ = 0; localZ < 16; localZ++) {
						int z = baseZ + localZ;
						int dz = z - center.getZ();
						if (dx * dx + dz * dz > radiusSq) {
							continue;
						}
						BlockState state = section.getBlockState(localX, localY, localZ);
						if (targetBlocks.contains(state.getBlock())) {
							pending.add(new BlockPos(x, y, z));
							if (pending.size() >= MAX_MATCHES) {
								return;
							}
						}
					}
				}
			}
		}
	}

	@Override
	public void onRender2D(Render2DEvent event) {
		if (matches.isEmpty()) {
			return;
		}
		MinecraftClient client = MinecraftClient.getInstance();
		ClientPlayerEntity player = client.player;
		if (player == null || client.world == null || !RenderMatrices.isReady()) {
			return;
		}
		DrawContext context = event.context();
		double maxRangeSq = range.getValue() * range.getValue();
		int argb = EspColors.resolve(color.getValue(), 0xFFFFFF00);
		boolean drawFill = fill.getValue();
		boolean showLabels = labels.getValue();

		for (BlockPos pos : matches) {
			double distanceSq = player.squaredDistanceTo(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5);
			if (distanceSq > maxRangeSq) {
				continue;
			}
			Box box = BLOCK_BOX.offset(pos);
			String label = null;
			if (showLabels) {
				String name = client.world.getBlockState(pos).getBlock().getName().getString();
				label = name + " " + String.format(Locale.ROOT, "%.0f", Math.sqrt(distanceSq)) + "m";
			}
			EspRenderer.drawBox(context, box, argb, drawFill, label, -1.0F);
		}
	}
}
