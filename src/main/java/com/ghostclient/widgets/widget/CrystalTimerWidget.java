package com.ghostclient.widgets.widget;

import com.ghostclient.widgets.WidgetCategory;
import com.ghostclient.widgets.WidgetContext;
import com.ghostclient.widgets.WidgetRenderer;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.decoration.EndCrystalEntity;

/**
 * Shows how many end crystals are near you and, when one disappears, how long ago
 * that happened. It never shows a fuse time because crystals have no fuse value.
 */
public final class CrystalTimerWidget extends SingleLineWidget {
	private static final long EVENT_WINDOW_MS = 5000L;

	private final Set<Integer> seenIds = new HashSet<>();
	private float scanTimer;
	private boolean scanned;
	private int nearbyCount;
	private long lastGoneMs;

	public CrystalTimerWidget() {
		super("crystal_timer", "Crystal Timer", "Shows nearby end crystals and the time since the last one disappeared.",
				WidgetCategory.COMBAT, 0.80, 0.95);
	}

	@Override
	protected void refresh(WidgetContext ctx, TextRenderer tr) {
		scanTimer += ctx.delta();
		if (!scanned || scanTimer >= 0.2F) {
			scanned = true;
			scanTimer = 0.0F;
			scan(ctx);
		}
		long now = System.currentTimeMillis();
		boolean recent = now - lastGoneMs <= EVENT_WINDOW_MS;
		if (nearbyCount == 0 && !recent) {
			if (ctx.isPreview()) {
				label = "Crystal";
				value = "0 nearby";
			}
			return;
		}
		label = "Crystal";
		value = nearbyCount + " nearby";
		if (recent) {
			value += String.format(Locale.ROOT, "  %.1fs", (now - lastGoneMs) / 1000.0);
		}
		valueColor = nearbyCount > 0 ? ctx.accent() : WidgetRenderer.TEXT_DIM;
	}

	private void scan(WidgetContext ctx) {
		ClientPlayerEntity player = ctx.player();
		if (player == null || ctx.world() == null) {
			nearbyCount = 0;
			seenIds.clear();
			return;
		}
		List<EndCrystalEntity> crystals = ctx.world().getEntitiesByClass(EndCrystalEntity.class,
				player.getBoundingBox().expand(64.0), entity -> true);
		Set<Integer> present = new HashSet<>();
		for (EndCrystalEntity crystal : crystals) {
			present.add(crystal.getId());
		}
		boolean anyGone = false;
		for (Integer id : seenIds) {
			if (!present.contains(id)) {
				anyGone = true;
				break;
			}
		}
		if (anyGone) {
			lastGoneMs = System.currentTimeMillis();
		}
		seenIds.clear();
		seenIds.addAll(present);
		nearbyCount = present.size();
	}
}
