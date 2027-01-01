package com.ghostclient.module.render;

import com.ghostclient.event.Render2DEvent;
import com.ghostclient.keybind.Keybind;
import com.ghostclient.module.Category;
import com.ghostclient.module.CompatStatus;
import com.ghostclient.module.Module;
import com.ghostclient.render.EspRenderer;
import com.ghostclient.render.RenderMatrices;
import com.ghostclient.setting.BoolSetting;
import com.ghostclient.setting.NumberSetting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.util.Window;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.decoration.ArmorStandEntity;
import org.joml.Vector3f;

/** Draws lines from your screen to other players and optionally nearby mobs. */
public final class TracersModule extends Module {
	private static final int PLAYER_COLOR = 0xFFFF6B6B;
	private static final int MOB_COLOR = 0xFFFFBE6B;

	private final NumberSetting range = addSetting(
			new NumberSetting("range", "Range", 96.0, 16.0, 256.0, 8.0));
	private final BoolSetting includeMobs = addSetting(
			new BoolSetting("mobs", "Include Mobs", false));
	private final BoolSetting fromCenter = addSetting(
			new BoolSetting("from_center", "Start At Center", false));

	private final Vector3f point = new Vector3f();

	public TracersModule() {
		super("tracers", "Tracers", "Draws lines from your screen to entities around you.",
				Category.RENDER, Keybind.NONE, CompatStatus.UNTESTED);
	}

	@Override
	public void onRender2D(Render2DEvent event) {
		MinecraftClient client = MinecraftClient.getInstance();
		ClientWorld world = client.world;
		ClientPlayerEntity player = client.player;
		if (world == null || player == null || !RenderMatrices.isReady()) {
			return;
		}
		Window window = client.getWindow();
		int originX = window.getScaledWidth() / 2;
		int originY = fromCenter.getValue() ? window.getScaledHeight() / 2 : window.getScaledHeight();
		double maxRangeSq = range.getValue() * range.getValue();
		DrawContext context = event.context();

		for (AbstractClientPlayerEntity other : world.getPlayers()) {
			if (other == player || other.isRemoved() || !other.isAlive() || other.isSpectator()) {
				continue;
			}
			if (other.squaredDistanceTo(player) > maxRangeSq) {
				continue;
			}
			drawTracer(context, other, originX, originY, PLAYER_COLOR);
		}

		if (includeMobs.getValue()) {
			for (Entity entity : world.getEntities()) {
				if (!(entity instanceof LivingEntity living) || living == player || living instanceof AbstractClientPlayerEntity
						|| living instanceof ArmorStandEntity || !living.isAlive() || living.isRemoved()) {
					continue;
				}
				if (living.squaredDistanceTo(player) > maxRangeSq) {
					continue;
				}
				drawTracer(context, living, originX, originY, MOB_COLOR);
			}
		}
	}

	private void drawTracer(DrawContext context, Entity entity, int originX, int originY, int color) {
		double x = entity.getX();
		double y = entity.getBodyY(0.5);
		double z = entity.getZ();
		if (!RenderMatrices.project(x, y, z, point)) {
			return;
		}
		EspRenderer.drawLine(context, originX, originY, Math.round(point.x), Math.round(point.y), color);
	}
}
