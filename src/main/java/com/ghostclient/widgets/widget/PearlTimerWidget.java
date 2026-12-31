package com.ghostclient.widgets.widget;

import com.ghostclient.widgets.WidgetCategory;
import com.ghostclient.widgets.WidgetContext;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.projectile.thrown.EnderPearlEntity;

/**
 * Tracks thrown ender pearls seen by this client and shows the time since the oldest
 * pearl appeared. The time is measured locally; no flight time is estimated.
 */
public final class PearlTimerWidget extends SingleLineWidget {
	private final Map<Integer, Long> pearls = new HashMap<>();
	private float scanTimer;
	private boolean scanned;
	private long oldestAgeMs = -1L;
	private int count;

	public PearlTimerWidget() {
		super("pearl_timer", "Pearl Timer", "Shows the time since your thrown ender pearls appeared.",
				WidgetCategory.MOVEMENT, 0.80, 0.85);
	}

	@Override
	protected void refresh(WidgetContext ctx, TextRenderer tr) {
		scanTimer += ctx.delta();
		if (!scanned || scanTimer >= 0.2F) {
			scanned = true;
			scanTimer = 0.0F;
			scan(ctx);
		}
		if (count == 0) {
			if (ctx.isPreview()) {
				label = "Pearl";
				value = "0.4s";
			}
			return;
		}
		label = "Pearl";
		String value = String.format(Locale.ROOT, "%.1fs", oldestAgeMs / 1000.0);
		if (count > 1) {
			value += " (" + count + ")";
		}
		this.value = value;
		valueColor = ctx.accent();
	}

	private void scan(WidgetContext ctx) {
		ClientPlayerEntity player = ctx.player();
		if (player == null || ctx.world() == null) {
			pearls.clear();
			count = 0;
			oldestAgeMs = -1L;
			return;
		}
		long now = System.currentTimeMillis();
		List<EnderPearlEntity> list = ctx.world().getEntitiesByClass(EnderPearlEntity.class,
				player.getBoundingBox().expand(128.0), entity -> true);
		Iterator<Map.Entry<Integer, Long>> iterator = pearls.entrySet().iterator();
		boolean[] present = new boolean[list.size()];
		while (iterator.hasNext()) {
			Map.Entry<Integer, Long> entry = iterator.next();
			boolean found = false;
			for (int i = 0; i < list.size(); i++) {
				if (list.get(i).getId() == entry.getKey()) {
					found = true;
					present[i] = true;
					break;
				}
			}
			if (!found) {
				iterator.remove();
			}
		}
		for (int i = 0; i < list.size(); i++) {
			if (!present[i]) {
				pearls.put(list.get(i).getId(), now);
			}
		}
		count = pearls.size();
		long oldest = Long.MAX_VALUE;
		for (long firstSeen : pearls.values()) {
			if (firstSeen < oldest) {
				oldest = firstSeen;
			}
		}
		oldestAgeMs = count == 0 ? -1L : Math.max(0L, now - oldest);
	}
}
