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
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Iterator;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.world.ClientWorld;
import org.joml.Vector3f;

/** Records where you walk and draws a line along the recent path. */
public final class BreadcrumbsModule extends Module {
	private record Point(double x, double y, double z, long expiresNanos) {
	}

	private final NumberSetting lifetime = addSetting(
			new NumberSetting("lifetime", "Lifetime (s)", 30.0, 5.0, 120.0, 5.0));
	private final NumberSetting spacing = addSetting(
			new NumberSetting("spacing", "Spacing", 0.6, 0.2, 2.0, 0.1));
	private final BoolSetting fill = addSetting(
			new BoolSetting("line", "Draw Line", true));

	private final Deque<Point> points = new ArrayDeque<>();
	private final Vector3f point = new Vector3f();

	public BreadcrumbsModule() {
		super("breadcrumbs", "Breadcrumbs", "Draws a trail along the path you recently walked.",
				Category.RENDER, Keybind.NONE, CompatStatus.UNTESTED);
	}

	@Override
	protected void onEnabled() {
		points.clear();
	}

	@Override
	protected void onDisabled() {
		points.clear();
	}

	@Override
	public void onWorldChange(ClientWorld world) {
		points.clear();
	}

	@Override
	public void onTick(MinecraftClient client) {
		ClientPlayerEntity player = client.player;
		if (player == null || client.world == null || !player.isAlive()) {
			return;
		}
		long now = System.nanoTime();
		long ttl = (long) (lifetime.getValue() * 1_000_000_000.0);
		Iterator<Point> iterator = points.iterator();
		while (iterator.hasNext()) {
			if (iterator.next().expiresNanos() < now) {
				iterator.remove();
			} else {
				break;
			}
		}
		Point last = points.peekLast();
		if (last != null) {
			double dx = player.getX() - last.x();
			double dy = player.getY() - last.y();
			double dz = player.getZ() - last.z();
			if (dx * dx + dy * dy + dz * dz < spacing.getValue() * spacing.getValue()) {
				return;
			}
		}
		points.addLast(new Point(player.getX(), player.getY() + 0.1, player.getZ(), now + ttl));
		while (points.size() > 512) {
			points.removeFirst();
		}
	}

	@Override
	public void onRender2D(Render2DEvent event) {
		if (!fill.getValue() || points.size() < 2 || !RenderMatrices.isReady()) {
			return;
		}
		DrawContext context = event.context();
		boolean hasPrevious = false;
		int prevX = 0;
		int prevY = 0;
		for (Point p : points) {
			if (!RenderMatrices.project(p.x(), p.y(), p.z(), point)) {
				hasPrevious = false;
				continue;
			}
			int px = Math.round(point.x);
			int py = Math.round(point.y);
			if (hasPrevious) {
				EspRenderer.drawLine(context, prevX, prevY, px, py, 0xC06FE3B0);
			}
			prevX = px;
			prevY = py;
			hasPrevious = true;
		}
	}
}
