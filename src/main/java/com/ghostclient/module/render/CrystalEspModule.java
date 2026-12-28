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
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.Entity;
import net.minecraft.entity.decoration.EndCrystalEntity;
import net.minecraft.util.math.Box;

public final class CrystalEspModule extends Module {
	private final NumberSetting range = addSetting(
			new NumberSetting("range", "Range", 48.0, 8.0, 128.0, 4.0));
	private final ModeSetting color = addSetting(
			new ModeSetting("color", "Color", "Pink", EspColors.PRESETS));
	private final ModeSetting style = addSetting(
			new ModeSetting("style", "Style", "Outline", "Outline", "Fill", "Both"));
	private final BoolSetting showLabels = addSetting(
			new BoolSetting("labels", "Show Labels", false));

	public CrystalEspModule() {
		super("crystal_esp", "Crystal ESP", "Highlights visible End Crystals.", Category.RENDER, Keybind.NONE);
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
		float tickProgress = event.tickCounter().getTickProgress(false);
		double maxRangeSq = range.getValue() * range.getValue();
		String styleValue = style.getValue();
		boolean drawFill = "Fill".equals(styleValue) || "Both".equals(styleValue);
		boolean drawOutline = "Outline".equals(styleValue) || "Both".equals(styleValue);
		int argb = EspColors.resolve(color.getValue(), 0xFFFF5FD2);
		boolean labels = showLabels.getValue();

		for (Entity entity : world.getEntities()) {
			if (!(entity instanceof EndCrystalEntity crystal) || crystal.isRemoved()) {
				continue;
			}
			double distanceSq = crystal.squaredDistanceTo(player);
			if (distanceSq > maxRangeSq) {
				continue;
			}
			Box box = EspRenderer.interpolatedBox(crystal, tickProgress);
			String label = labels
					? "End Crystal " + String.format(Locale.ROOT, "%.1f", Math.sqrt(distanceSq)) + "m"
					: null;
			EspRenderer.drawBox(context, box, argb, drawFill, drawOutline, label, -1.0F);
		}
	}
}
