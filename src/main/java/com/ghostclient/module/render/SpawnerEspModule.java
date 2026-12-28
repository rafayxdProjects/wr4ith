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
import java.util.Locale;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.MobSpawnerBlockEntity;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;

public final class SpawnerEspModule extends Module {
	private static final Box BLOCK_BOX = new Box(0.1, 0.1, 0.1, 0.9, 0.9, 0.9);

	private final NumberSetting range = addSetting(
			new NumberSetting("range", "Range", 48.0, 8.0, 128.0, 4.0));
	private final ModeSetting color = addSetting(
			new ModeSetting("color", "Color", "Orange", EspColors.PRESETS));
	private final BoolSetting fill = addSetting(
			new BoolSetting("fill", "Fill Boxes", false));
	private final BoolSetting showLabels = addSetting(
			new BoolSetting("labels", "Show Labels", true));

	public SpawnerEspModule() {
		super("spawner_esp", "Spawner ESP", "Highlights mob spawners around you.", Category.RENDER, Keybind.NONE);
	}

	@Override
	public void onRender2D(Render2DEvent event) {
		MinecraftClient client = MinecraftClient.getInstance();
		ClientWorld world = client.world;
		ClientPlayerEntity player = client.player;
		if (world == null || player == null || !RenderMatrices.isReady()) {
			return;
		}

		DrawContext context = event.context();
		double maxRangeSq = range.getValue() * range.getValue();
		int argb = EspColors.resolve(color.getValue(), 0xFFFF9E64);
		boolean drawFill = fill.getValue();
		boolean labels = showLabels.getValue();

		for (BlockEntity blockEntity : world.getBlockEntities()) {
			if (!(blockEntity instanceof MobSpawnerBlockEntity) || blockEntity.isRemoved()) {
				continue;
			}
			BlockPos pos = blockEntity.getPos();
			double distanceSq = player.squaredDistanceTo(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5);
			if (distanceSq > maxRangeSq) {
				continue;
			}
			Box box = BLOCK_BOX.offset(pos);
			String label = labels
					? "Spawner " + String.format(Locale.ROOT, "%.0f", Math.sqrt(distanceSq)) + "m"
					: null;
			EspRenderer.drawBox(context, box, argb, drawFill, label, -1.0F);
		}
	}
}
