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
import net.minecraft.entity.projectile.ProjectileEntity;
import net.minecraft.util.math.Box;

public final class ProjectileEspModule extends Module {
	private final NumberSetting range = addSetting(
			new NumberSetting("range", "Range", 64.0, 16.0, 128.0, 8.0));
	private final ModeSetting color = addSetting(
			new ModeSetting("color", "Color", "Cyan", EspColors.PRESETS));
	private final ModeSetting style = addSetting(
			new ModeSetting("style", "Style", "Outline", "Outline", "Fill", "Both"));
	private final BoolSetting trajectory = addSetting(
			new BoolSetting("trajectory", "Show Trajectory", true));
	private final NumberSetting trajectoryTicks = addSetting(
			new NumberSetting("trajectory_ticks", "Trajectory Ticks", 20.0, 5.0, 60.0, 5.0));
	private final BoolSetting showNames = addSetting(
			new BoolSetting("names", "Show Names", true));

	public ProjectileEspModule() {
		super("projectile_esp", "Projectile ESP", "Highlights projectiles and their flight path.", Category.RENDER, Keybind.NONE);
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
		int argb = EspColors.resolve(color.getValue(), 0xFF4FE3FF);
		boolean showTrajectory = trajectory.getValue();
		int ticks = (int) Math.round(trajectoryTicks.getValue());
		boolean names = showNames.getValue();
		int trajectoryColor = EspRenderer.withAlpha(argb, 0.75F);

		for (Entity entity : world.getEntities()) {
			if (!(entity instanceof ProjectileEntity projectile) || projectile.isRemoved()) {
				continue;
			}
			double distanceSq = projectile.squaredDistanceTo(player);
			if (distanceSq > maxRangeSq) {
				continue;
			}
			if (showTrajectory) {
				EspRenderer.drawTrajectory(context, projectile, tickProgress, ticks, trajectoryColor);
			}
			Box box = EspRenderer.interpolatedBox(projectile, tickProgress);
			String label = names
					? projectile.getName().getString() + " "
							+ String.format(Locale.ROOT, "%.1f", Math.sqrt(distanceSq)) + "m"
					: null;
			EspRenderer.drawBox(context, box, argb, drawFill, drawOutline, label, -1.0F);
		}
	}
}
