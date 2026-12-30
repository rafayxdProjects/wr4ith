package com.ghostclient.module.anarchy;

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
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.block.Blocks;
import net.minecraft.block.BlockState;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;

/**
 * Finds and highlights portal blocks near the player. The block scan is cached and
 * refreshed once per second, so it stays light on the client.
 */
public final class PortalEspModule extends Module {
	private static final long RESCAN_DELAY_NANOS = 1_000_000_000L;
	private static final int MAX_MATCHES = 192;
	private static final String MODE_ALL = "All";
	private static final String MODE_NETHER = "Nether";
	private static final String MODE_END = "End";

	private final NumberSetting range = addSetting(
			new NumberSetting("range", "Range", 24.0, 8.0, 40.0, 4.0));
	private final ModeSetting mode = addSetting(
			new ModeSetting("mode", "Portals", MODE_ALL, MODE_ALL, MODE_NETHER, MODE_END));
	private final ModeSetting color = addSetting(
			new ModeSetting("color", "Color", "Purple", EspColors.PRESETS));
	private final ModeSetting style = addSetting(
			new ModeSetting("style", "Style", "Both", "Outline", "Fill", "Both"));
	private final BoolSetting labels = addSetting(
			new BoolSetting("labels", "Show Labels", true));

	private final List<BlockPos> matches = new ArrayList<>();
	private long nextScanNanos;

	public PortalEspModule() {
		super("portal_esp", "Portal ESP",
				"Highlights Nether and End portal blocks near you.",
				Category.ANARCHY, Keybind.NONE);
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
		if (now < nextScanNanos) {
			return;
		}
		nextScanNanos = now + RESCAN_DELAY_NANOS;
		int radius = (int) Math.ceil(range.getValue());
		BlockPos center = player.getBlockPos();
		boolean nether = MODE_NETHER.equals(mode.getValue());
		boolean end = MODE_END.equals(mode.getValue());
		boolean any = MODE_ALL.equals(mode.getValue());
		matches.clear();
		for (int dx = -radius; dx <= radius; dx++) {
			for (int dz = -radius; dz <= radius; dz++) {
				if (dx * dx + dz * dz > radius * radius) {
					continue;
				}
				for (int dy = -8; dy <= 20; dy++) {
					BlockPos pos = center.add(dx, dy, dz);
					BlockState state = world.getBlockState(pos);
					boolean isNether = state.isOf(Blocks.NETHER_PORTAL);
					boolean isEnd = state.isOf(Blocks.END_PORTAL) || state.isOf(Blocks.END_GATEWAY)
							|| state.isOf(Blocks.END_PORTAL_FRAME);
					if (!((any && (isNether || isEnd)) || (nether && isNether) || (end && isEnd))) {
						continue;
					}
					matches.add(pos);
					if (matches.size() >= MAX_MATCHES) {
						return;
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
		ClientWorld world = client.world;
		if (player == null || world == null || !RenderMatrices.isReady()) {
			return;
		}
		DrawContext context = event.context();
		double maxRangeSq = range.getValue() * range.getValue();
		String styleValue = style.getValue();
		boolean drawFill = "Fill".equals(styleValue) || "Both".equals(styleValue);
		boolean drawOutline = "Outline".equals(styleValue) || "Both".equals(styleValue);
		int argb = EspColors.resolve(color.getValue(), 0xFFB46BFF);
		boolean showLabels = labels.getValue();
		for (BlockPos pos : matches) {
			double distanceSq = player.squaredDistanceTo(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5);
			if (distanceSq > maxRangeSq) {
				continue;
			}
			BlockState state = world.getBlockState(pos);
			String kind = state.isOf(Blocks.NETHER_PORTAL) ? "Nether"
					: state.isOf(Blocks.END_PORTAL) ? "End"
					: state.isOf(Blocks.END_GATEWAY) ? "Gateway" : "Frame";
			Box box = new Box(pos.getX() + 0.05, pos.getY() + 0.05, pos.getZ() + 0.05,
					pos.getX() + 0.95, pos.getY() + 0.95, pos.getZ() + 0.95);
			String label = showLabels
					? kind + " " + String.format(Locale.ROOT, "%.1f", Math.sqrt(distanceSq)) + "m"
					: null;
			EspRenderer.drawBox(context, box, argb, drawFill, drawOutline, label, -1.0F);
		}
	}
}
