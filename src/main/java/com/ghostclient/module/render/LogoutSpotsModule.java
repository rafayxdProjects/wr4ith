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
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.math.Box;

/**
 * Remembers where you last saw a player and marks the spot after that player leaves the
 * server. Spots are kept in memory for this session only and clear on a world change.
 */
public final class LogoutSpotsModule extends Module {
	private record Seen(String name, double x, double y, double z, long lastSeenNanos) {
	}

	private record Spot(String name, double x, double y, double z, long expiresNanos) {
	}

	private static final int COLOR = 0xFFFFD166;

	private final NumberSetting range = addSetting(
			new NumberSetting("range", "Track Range", 64.0, 8.0, 128.0, 4.0));
	private final NumberSetting lifetime = addSetting(
			new NumberSetting("lifetime", "Lifetime (s)", 120.0, 10.0, 600.0, 10.0));
	private final BoolSetting labels = addSetting(
			new BoolSetting("labels", "Show Labels", true));

	private final Map<UUID, Seen> tracked = new HashMap<>();
	private final List<Spot> spots = new ArrayList<>();

	public LogoutSpotsModule() {
		super("logout_spots", "LogoutSpots", "Marks where a player was last seen after they leave the server.",
				Category.RENDER, Keybind.NONE, CompatStatus.UNTESTED);
	}

	@Override
	protected void onEnabled() {
		clear();
	}

	@Override
	protected void onDisabled() {
		clear();
	}

	@Override
	public void onWorldChange(ClientWorld world) {
		clear();
	}

	private void clear() {
		tracked.clear();
		spots.clear();
	}

	@Override
	public void onTick(MinecraftClient client) {
		ClientWorld world = client.world;
		ClientPlayerEntity player = client.player;
		if (world == null || player == null) {
			return;
		}
		long now = System.nanoTime();
		double maxRangeSq = range.getValue() * range.getValue();
		Set<UUID> online = new HashSet<>();
		for (AbstractClientPlayerEntity other : world.getPlayers()) {
			online.add(other.getUuid());
			if (other == player || other.isSpectator()) {
				continue;
			}
			if (other.squaredDistanceTo(player) > maxRangeSq) {
				continue;
			}
			tracked.put(other.getUuid(), new Seen(other.getName().getString(), other.getX(), other.getY(),
					other.getZ(), now));
		}
		long ttl = (long) (lifetime.getValue() * 1_000_000_000.0);
		Iterator<Map.Entry<UUID, Seen>> iterator = tracked.entrySet().iterator();
		while (iterator.hasNext()) {
			Map.Entry<UUID, Seen> entry = iterator.next();
			Seen seen = entry.getValue();
			if (!online.contains(entry.getKey())) {
				spots.add(new Spot(seen.name(), seen.x(), seen.y(), seen.z(), now + ttl));
				iterator.remove();
				while (spots.size() > 64) {
					spots.remove(0);
				}
			} else if (now - seen.lastSeenNanos() > 5_000_000_000L) {
				// Still online but out of track range; do not create a logout spot.
				iterator.remove();
			}
		}
		spots.removeIf(spot -> spot.expiresNanos() < now);
	}

	@Override
	public void onRender2D(Render2DEvent event) {
		if (spots.isEmpty() || !RenderMatrices.isReady()) {
			return;
		}
		MinecraftClient client = MinecraftClient.getInstance();
		ClientPlayerEntity player = client.player;
		if (player == null) {
			return;
		}
		DrawContext context = event.context();
		for (Spot spot : spots) {
			Box box = new Box(spot.x() - 0.3, spot.y(), spot.z() - 0.3, spot.x() + 0.3, spot.y() + 1.8,
					spot.z() + 0.3);
			String label = null;
			if (labels.getValue()) {
				label = spot.name() + String.format(Locale.ROOT, " %.0fm",
						Math.sqrt(player.squaredDistanceTo(spot.x(), spot.y(), spot.z())));
			}
			EspRenderer.drawBox(context, box, COLOR, true, label, -1.0F);
		}
	}
}
