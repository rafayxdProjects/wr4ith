package com.ghostclient.module.base;

import com.ghostclient.event.Render2DEvent;
import com.ghostclient.keybind.Keybind;
import com.ghostclient.module.Category;
import com.ghostclient.module.CompatStatus;
import com.ghostclient.module.Module;
import com.ghostclient.setting.NumberSetting;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.Set;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.util.Window;
import net.minecraft.client.world.ClientWorld;

/**
 * Small session map of the chunks you have visited. The visited set is kept in memory
 * for this session and clears when you change worlds.
 */
public final class ExplorationMapModule extends Module {
	private static final int MAX_VISITED = 8192;
	private static final int BACKGROUND = 0xB80E0F11;
	private static final int UNVISITED = 0x5520232A;
	private static final int VISITED = 0xCC5CE07A;
	private static final int CURRENT = 0xFFB36BFF;

	private final NumberSetting radius = addSetting(
			new NumberSetting("radius", "Radius (chunks)", 4.0, 2.0, 8.0, 1.0));
	private final NumberSetting cell = addSetting(
			new NumberSetting("cell", "Cell Size", 6.0, 4.0, 10.0, 1.0));

	private final Set<Long> visited = new LinkedHashSet<>();

	public ExplorationMapModule() {
		super("exploration_map", "ExplorationMap", "Shows a small map of the chunks you visited this session.",
				Category.BASE_FINDING, Keybind.NONE, CompatStatus.UNTESTED);
	}

	@Override
	protected void onEnabled() {
		visited.clear();
	}

	@Override
	protected void onDisabled() {
		visited.clear();
	}

	@Override
	public void onWorldChange(ClientWorld world) {
		visited.clear();
	}

	@Override
	public void onTick(MinecraftClient client) {
		ClientPlayerEntity player = client.player;
		if (player == null || client.world == null) {
			return;
		}
		int cx = player.getBlockX() >> 4;
		int cz = player.getBlockZ() >> 4;
		long key = chunkKey(cx, cz);
		if (visited.contains(key)) {
			return;
		}
		visited.add(key);
		while (visited.size() > MAX_VISITED) {
			Iterator<Long> iterator = visited.iterator();
			iterator.next();
			iterator.remove();
		}
	}

	@Override
	public void onRender2D(Render2DEvent event) {
		MinecraftClient client = MinecraftClient.getInstance();
		ClientPlayerEntity player = client.player;
		if (player == null || client.world == null) {
			return;
		}
		Window window = client.getWindow();
		DrawContext context = event.context();
		int r = (int) Math.round(radius.getValue());
		int size = r * 2 + 1;
		int cellSize = (int) Math.round(cell.getValue());
		int grid = size * cellSize;
		int x0 = (window.getScaledWidth() - grid) / 2;
		int y0 = 8;
		context.fill(x0 - 3, y0 - 3, x0 + grid + 3, y0 + grid + 3, BACKGROUND);
		int centerChunkX = player.getBlockX() >> 4;
		int centerChunkZ = player.getBlockZ() >> 4;
		for (int dz = -r; dz <= r; dz++) {
			for (int dx = -r; dx <= r; dx++) {
				int cx = centerChunkX + dx;
				int cz = centerChunkZ + dz;
				boolean current = dx == 0 && dz == 0;
				boolean seen = visited.contains(chunkKey(cx, cz));
				int color = current ? CURRENT : (seen ? VISITED : UNVISITED);
				int px = x0 + (dx + r) * cellSize;
				int py = y0 + (dz + r) * cellSize;
				context.fill(px, py, px + cellSize - 1, py + cellSize - 1, color);
			}
		}
	}

	private static long chunkKey(int cx, int cz) {
		return ((long) cx << 32) ^ (cz & 0xffffffffL);
	}
}
