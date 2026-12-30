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
import net.minecraft.block.BlockState;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;

/**
 * Finds safe holes near the player: a free 2-block-high space with a solid floor and
 * solid walls on all four sides. The scan is cached and refreshed twice per second.
 */
public final class HoleEspModule extends Module {
	private static final long RESCAN_DELAY_NANOS = 500_000_000L;
	private static final int MAX_MATCHES = 256;
	private static final String WALLS_ANY = "Any Solid";
	private static final String WALLS_BLAST = "Blast Resistant";
	private static final BlockPos[] SIDES = {
			new BlockPos(1, 0, 0), new BlockPos(-1, 0, 0), new BlockPos(0, 0, 1), new BlockPos(0, 0, -1)
	};

	private final NumberSetting range = addSetting(
			new NumberSetting("range", "Range", 8.0, 4.0, 16.0, 1.0));
	private final ModeSetting color = addSetting(
			new ModeSetting("color", "Color", "Green", EspColors.PRESETS));
	private final ModeSetting style = addSetting(
			new ModeSetting("style", "Style", "Both", "Outline", "Fill", "Both"));
	private final ModeSetting walls = addSetting(
			new ModeSetting("walls", "Walls", WALLS_BLAST, WALLS_ANY, WALLS_BLAST));
	private final ModeSetting floor = addSetting(
			new ModeSetting("floor", "Floor", WALLS_BLAST, WALLS_ANY, WALLS_BLAST));
	private final BoolSetting showLabels = addSetting(
			new BoolSetting("labels", "Show Labels", false));

	private final List<BlockPos> matches = new ArrayList<>();
	private long nextScanNanos;

	public HoleEspModule() {
		super("hole_esp", "Hole ESP", "Highlights safe holes with a blast resistant floor and walls.",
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
		boolean blastWalls = WALLS_BLAST.equals(walls.getValue());
		boolean blastFloor = WALLS_BLAST.equals(floor.getValue());
		matches.clear();
		for (int dx = -radius; dx <= radius; dx++) {
			for (int dz = -radius; dz <= radius; dz++) {
				if (dx * dx + dz * dz > radius * radius) {
					continue;
				}
				for (int dy = -2; dy <= 1; dy++) {
					BlockPos pos = center.add(dx, dy, dz);
					if (isHole(world, pos, blastWalls, blastFloor)) {
						matches.add(pos);
						if (matches.size() >= MAX_MATCHES) {
							return;
						}
					}
				}
			}
		}
	}

	private static boolean isHole(ClientWorld world, BlockPos pos, boolean blastWalls, boolean blastFloor) {
		BlockState feet = world.getBlockState(pos);
		if (!isFree(feet) || !isFree(world.getBlockState(pos.up()))) {
			return false;
		}
		BlockPos floorPos = pos.down();
		BlockState floorState = world.getBlockState(floorPos);
		if (!isSolid(world, floorPos, floorState)
				|| (blastFloor && !com.ghostclient.module.combat.CombatHelper.isBlastResistant(floorState))) {
			return false;
		}
		for (BlockPos offset : SIDES) {
			BlockPos side = pos.add(offset);
			if (!isWall(world, side, blastWalls) || !isWall(world, side.up(), blastWalls)) {
				return false;
			}
		}
		return true;
	}

	private static boolean isFree(BlockState state) {
		return state.isAir() || state.isReplaceable();
	}

	private static boolean isSolid(ClientWorld world, BlockPos pos, BlockState state) {
		return !state.isAir() && !state.getCollisionShape(world, pos).isEmpty();
	}

	private static boolean isWall(ClientWorld world, BlockPos pos, boolean blastResistant) {
		BlockState state = world.getBlockState(pos);
		if (blastResistant) {
			return com.ghostclient.module.combat.CombatHelper.isBlastResistant(state);
		}
		return isSolid(world, pos, state);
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
		String styleValue = style.getValue();
		boolean drawFill = "Fill".equals(styleValue) || "Both".equals(styleValue);
		boolean drawOutline = "Outline".equals(styleValue) || "Both".equals(styleValue);
		int argb = EspColors.resolve(color.getValue(), 0xFF5CE07A);
		boolean labels = showLabels.getValue();

		for (BlockPos pos : matches) {
			double distanceSq = player.squaredDistanceTo(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5);
			if (distanceSq > maxRangeSq) {
				continue;
			}
			Box box = new Box(pos.getX() + 0.05, pos.getY(), pos.getZ() + 0.05,
					pos.getX() + 0.95, pos.getY() + 1.8, pos.getZ() + 0.95);
			String label = labels
					? "Hole " + String.format(Locale.ROOT, "%.1f", Math.sqrt(distanceSq)) + "m"
					: null;
			EspRenderer.drawBox(context, box, argb, drawFill, drawOutline, label, -1.0F);
		}
	}
}
