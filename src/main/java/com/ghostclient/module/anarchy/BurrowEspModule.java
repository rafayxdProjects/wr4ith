package com.ghostclient.module.anarchy;

import com.ghostclient.event.Render2DEvent;
import com.ghostclient.keybind.Keybind;
import com.ghostclient.module.Category;
import com.ghostclient.module.Module;
import com.ghostclient.module.combat.CombatHelper;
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
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.Box;

/**
 * Highlights players whose feet are inside a solid block (burrowed players).
 */
public final class BurrowEspModule extends Module {
	private final NumberSetting range = addSetting(
			new NumberSetting("range", "Range", 48.0, 8.0, 128.0, 4.0));
	private final ModeSetting color = addSetting(
			new ModeSetting("color", "Color", "Orange", EspColors.PRESETS));
	private final ModeSetting style = addSetting(
			new ModeSetting("style", "Style", "Outline", "Outline", "Fill", "Both"));
	private final BoolSetting labels = addSetting(
			new BoolSetting("labels", "Show Labels", true));

	public BurrowEspModule() {
		super("burrow_esp", "Burrow ESP",
				"Highlights players who are burrowed in a block at their feet.",
				Category.ANARCHY, Keybind.NONE);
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
		int argb = EspColors.resolve(color.getValue(), 0xFFFFBE6B);
		boolean showLabels = labels.getValue();

		for (Entity entity : world.getEntities()) {
			if (!(entity instanceof PlayerEntity target) || target == player) {
				continue;
			}
			if (!target.isAlive() || target.isRemoved() || target.isSpectator()) {
				continue;
			}
			double distanceSq = target.squaredDistanceTo(player);
			if (distanceSq > maxRangeSq) {
				continue;
			}
			// A burrowed player has a solid block at the feet position.
			if (!CombatHelper.isSolid(world, target.getBlockPos())) {
				continue;
			}
			Box box = EspRenderer.interpolatedBox(target, tickProgress);
			String label = showLabels
					? target.getName().getString() + " "
							+ String.format(Locale.ROOT, "%.1f", Math.sqrt(distanceSq)) + "m"
					: null;
			EspRenderer.drawBox(context, box, argb, drawFill, drawOutline, label, -1.0F);
		}
	}
}
