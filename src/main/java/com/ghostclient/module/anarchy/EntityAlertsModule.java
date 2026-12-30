package com.ghostclient.module.anarchy;

import com.ghostclient.GhostClient;
import com.ghostclient.event.Render2DEvent;
import com.ghostclient.friends.FriendManager;
import com.ghostclient.gui.GuiTheme;
import com.ghostclient.keybind.Keybind;
import com.ghostclient.module.Category;
import com.ghostclient.module.Module;
import com.ghostclient.notify.Notifier;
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
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.util.Window;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.decoration.ArmorStandEntity;
import net.minecraft.entity.player.PlayerEntity;

/**
 * Alerts when a player or entity enters your range. Shows a compact on-screen list
 * and can also send one chat line per new contact.
 */
public final class EntityAlertsModule extends Module {
	private static final int TEXT = 0xFFF2F4F8;
	private static final int DIM = 0xFF9AA2AE;
	private static final int ACCENT = 0xFFE7EAF0;

	private record Alert(String name, double distance, long untilMillis) {
	}

	private final NumberSetting range = addSetting(
			new NumberSetting("range", "Range", 32.0, 8.0, 128.0, 4.0));
	private final BoolSetting playersOnly = addSetting(
			new BoolSetting("players_only", "Players Only", true));
	private final BoolSetting ignoreFriends = addSetting(
			new BoolSetting("ignore_friends", "Ignore Friends", true));
	private final BoolSetting overlay = addSetting(
			new BoolSetting("overlay", "Show Overlay", true));
	private final BoolSetting chat = addSetting(
			new BoolSetting("chat", "Chat Alert", false));
	private final NumberSetting duration = addSetting(
			new NumberSetting("duration", "Alert Time (s)", 4.0, 1.0, 10.0, 1.0));

	private final Set<UUID> inside = new HashSet<>();
	private final Map<UUID, Alert> alerts = new HashMap<>();

	public EntityAlertsModule() {
		super("entity_alerts", "Entity Alerts",
				"Alerts you when a player or entity enters your range.",
				Category.ANARCHY, Keybind.NONE);
	}

	@Override
	protected void onEnabled() {
		reset();
	}

	@Override
	protected void onDisabled() {
		reset();
	}

	@Override
	public void onWorldChange(ClientWorld world) {
		reset();
	}

	private void reset() {
		inside.clear();
		alerts.clear();
	}

	@Override
	public void onTick(MinecraftClient client) {
		ClientPlayerEntity player = client.player;
		ClientWorld world = client.world;
		if (player == null || world == null) {
			return;
		}
		long now = System.currentTimeMillis();
		alerts.values().removeIf(alert -> alert.untilMillis() <= now);

		double maxRangeSq = range.getValue() * range.getValue();
		Set<UUID> seen = new HashSet<>();
		FriendManager friends = GhostClient.get() == null ? null : GhostClient.get().getFriendManager();
		for (Entity entity : world.getEntities()) {
			if (entity == player || !(entity instanceof LivingEntity living)) {
				continue;
			}
			if (living instanceof ArmorStandEntity || !living.isAlive() || living.isRemoved() || living.isSpectator()) {
				continue;
			}
			if (playersOnly.getValue() && !(living instanceof PlayerEntity)) {
				continue;
			}
			double distanceSq = living.squaredDistanceTo(player);
			if (distanceSq > maxRangeSq) {
				continue;
			}
			UUID id = living.getUuid();
			seen.add(id);
			if (inside.contains(id)) {
				continue;
			}
			String name = living.getName().getString();
			if (ignoreFriends.getValue() && friends != null && friends.isFriend(name)) {
				continue;
			}
			double distance = Math.sqrt(distanceSq);
			long until = now + (long) (duration.getValue() * 1000.0);
			alerts.put(id, new Alert(name, distance, until));
			if (chat.getValue()) {
				Notifier.info("Nearby: " + name + " (" + String.format(Locale.ROOT, "%.1f", distance) + "m)",
						Notifier.MODULE_NAME_COLOR);
			}
		}
		inside.clear();
		inside.addAll(seen);
	}

	@Override
	public void onRender2D(Render2DEvent event) {
		if (!overlay.getValue() || alerts.isEmpty()) {
			return;
		}
		MinecraftClient client = MinecraftClient.getInstance();
		ClientPlayerEntity player = client.player;
		if (player == null || client.world == null) {
			return;
		}
		long now = System.currentTimeMillis();
		List<Alert> active = new ArrayList<>();
		for (Alert alert : alerts.values()) {
			if (alert.untilMillis() > now) {
				active.add(alert);
			}
		}
		if (active.isEmpty()) {
			return;
		}
		TextRenderer tr = client.textRenderer;
		DrawContext context = event.context();
		Window window = client.getWindow();
		int rowH = 11;
		int width = 112;
		for (Alert alert : active) {
			int row = tr.getWidth(alert.name()) + 6 + tr.getWidth(formatDistance(alert.distance()));
			width = Math.max(width, row + 22);
		}
		width = Math.min(width, Math.max(90, window.getScaledWidth() - 16));
		int height = 16 + active.size() * rowH + 4;
		int x = window.getScaledWidth() - width - 8;
		int y = 8;
		GuiTheme.roundedBox(context, x, y, width, height, 5, 0xD90D0F13, 0xFF252932);
		GuiTheme.fill(context, x + 5, y + 6, 2, 8, ACCENT);
		context.drawText(tr, "NEARBY", x + 11, y + 6, DIM, false);
		int cursorY = y + 17;
		for (Alert alert : active) {
			long remaining = Math.max(0L, alert.untilMillis() - now);
			float alpha = Math.max(0.35F, Math.min(1.0F, remaining / 600.0F));
			String name = alert.name();
			int maxNameW = width - 22 - tr.getWidth(formatDistance(alert.distance())) - 4;
			if (tr.getWidth(name) > maxNameW && maxNameW > 8) {
				while (name.length() > 1 && tr.getWidth(name + "...") > maxNameW) {
					name = name.substring(0, name.length() - 1);
				}
				name = name + "...";
			}
			context.drawText(tr, name, x + 11, cursorY, GuiTheme.alpha(TEXT, alpha), false);
			String dist = formatDistance(alert.distance());
			context.drawText(tr, dist, x + width - 7 - tr.getWidth(dist), cursorY, GuiTheme.alpha(DIM, alpha), false);
			cursorY += rowH;
		}
	}

	private static String formatDistance(double distance) {
		return String.format(Locale.ROOT, "%.1fm", distance);
	}
}
