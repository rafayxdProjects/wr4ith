package com.ghostclient.module.render;

import com.ghostclient.event.Render2DEvent;
import com.ghostclient.keybind.Keybind;
import com.ghostclient.module.Category;
import com.ghostclient.module.Module;
import com.ghostclient.render.EspRenderer;
import com.ghostclient.render.RenderMatrices;
import com.ghostclient.setting.BoolSetting;
import com.ghostclient.setting.NumberSetting;
import java.util.Locale;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.decoration.ArmorStandEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.Box;

public final class EntityEspModule extends Module {
	private static final int COLOR = 0xFFF2C14E;

	private final NumberSetting range = addSetting(
			new NumberSetting("range", "Range", 48.0, 8.0, 128.0, 4.0));
	private final BoolSetting health = addSetting(
			new BoolSetting("health", "Health Bar", true));
	private final BoolSetting labels = addSetting(
			new BoolSetting("labels", "Show Names", true));
	private final BoolSetting distance = addSetting(
			new BoolSetting("distance", "Show Distance", true));
	private final BoolSetting fill = addSetting(
			new BoolSetting("fill", "Fill Boxes", false));

	public EntityEspModule() {
		super("entity_esp", "Entity ESP", "Highlights living entities around you.", Category.RENDER, Keybind.NONE);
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
		boolean showHealth = health.getValue();
		boolean showLabels = labels.getValue();
		boolean showDistance = distance.getValue();
		boolean drawFill = fill.getValue();

		for (Entity entity : world.getEntities()) {
			if (!(entity instanceof LivingEntity living) || living == player) {
				continue;
			}
			if (living instanceof PlayerEntity || living instanceof ArmorStandEntity) {
				continue;
			}
			if (!living.isAlive() || living.isRemoved() || living.isSpectator()) {
				continue;
			}
			double distanceSq = living.squaredDistanceTo(player);
			if (distanceSq > maxRangeSq) {
				continue;
			}

			Box box = EspRenderer.interpolatedBox(living, tickProgress);
			float healthFraction = showHealth ? living.getHealth() / living.getMaxHealth() : -1.0F;
			String label = null;
			if (showLabels) {
				label = showDistance
						? living.getName().getString() + " " + String.format(Locale.ROOT, "%.1f", Math.sqrt(distanceSq)) + "m"
						: living.getName().getString();
			}
			EspRenderer.drawBox(context, box, COLOR, drawFill, label, healthFraction);
		}
	}
}
