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
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.block.Blocks;
import net.minecraft.block.RespawnAnchorBlock;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;

/**
 * Highlights Respawn Anchors in range with their charge count. The scan is cached and
 * refreshed twice per second, so rendering only iterates the small match list.
 */
public final class AnchorEspModule extends Module {
	private static final long RESCAN_DELAY_NANOS = 500_000_000L;
	private static final int MAX_MATCHES = 256;

	private final NumberSetting range = addSetting(
			new NumberSetting("range", "Range", 12.0, 4.0, 32.0, 2.0));
	private final ModeSetting color = addSetting(
			new ModeSetting("color", "Color", "Orange", EspColors.PRESETS));
	private final ModeSetting style = addSetting(
			new ModeSetting("style", "Style", "Both", "Outline", "Fill", "Both"));
	private final BoolSetting showCharges = addSetting(
			new BoolSetting("charges", "Show Charges", true));
	private final BoolSetting showLabels = addSetting(
			new BoolSetting("labels", "Show Labels", false));

	private final List<BlockPos> matches = new ArrayList<>();
	private long nextScanNanos;

	public AnchorEspModule() {
		super("anchor_esp", "Anchor ESP", "Highlights Respawn Anchors and their charges.", Category.RENDER, Keybind.NONE);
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
		int vertical = Math.min(radius, 8);
		BlockPos center = player.getBlockPos();
		matches.clear();
		for (int dx = -radius; dx <= radius; dx++) {
			for (int dz = -radius; dz <= radius; dz++) {
				for (int dy = -vertical; dy <= vertical; dy++) {
					BlockPos pos = center.add(dx, dy, dz);
					if (!world.getBlockState(pos).isOf(Blocks.RESPAWN_ANCHOR)) {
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
		int argb = EspColors.resolve(color.getValue(), 0xFFFF9E64);
		boolean charges = showCharges.getValue();
		boolean labels = showLabels.getValue();

		for (BlockPos pos : matches) {
			double distanceSq = player.squaredDistanceTo(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5);
			if (distanceSq > maxRangeSq) {
				continue;
			}
			Box box = new Box(pos.getX() + 0.05, pos.getY(), pos.getZ() + 0.05,
					pos.getX() + 0.95, pos.getY() + 1.0, pos.getZ() + 0.95);
			String label = null;
			if (labels) {
				StringBuilder builder = new StringBuilder("Anchor");
				if (charges) {
					builder.append(' ').append(world.getBlockState(pos).get(RespawnAnchorBlock.CHARGES)).append("/4");
				}
				builder.append(' ').append(String.format(Locale.ROOT, "%.1f", Math.sqrt(distanceSq))).append('m');
				label = builder.toString();
			}
			EspRenderer.drawBox(context, box, argb, drawFill, drawOutline, label, -1.0F);
		}
	}
}
