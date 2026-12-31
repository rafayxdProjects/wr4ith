package com.ghostclient.widgets.widget;

import com.ghostclient.widgets.WidgetCategory;
import com.ghostclient.widgets.WidgetContext;
import com.ghostclient.widgets.WidgetRenderer;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.TntEntity;

/** Time left until the nearest primed TNT detonates, from the entity fuse value. */
public final class TntTimerWidget extends SingleLineWidget {
	private float scanTimer;
	private boolean scanned;
	private boolean primed;
	private int fuseTicks;

	public TntTimerWidget() {
		super("tnt_timer", "TNT Timer", "Shows the fuse countdown of the nearest primed TNT.",
				WidgetCategory.COMBAT, 0.80, 0.90);
	}

	@Override
	protected void refresh(WidgetContext ctx, TextRenderer tr) {
		scanTimer += ctx.delta();
		if (!scanned || scanTimer >= 0.2F) {
			scanned = true;
			scanTimer = 0.0F;
			scan(ctx);
		}
		if (!primed) {
			if (ctx.isPreview()) {
				label = "TNT";
				value = "3.2s";
			}
			return;
		}
		label = "TNT";
		value = String.format(Locale.ROOT, "%.1fs", fuseTicks / 20.0);
		valueColor = fuseTicks <= 40 ? WidgetRenderer.AMBER : WidgetRenderer.TEXT;
	}

	private void scan(WidgetContext ctx) {
		primed = false;
		fuseTicks = 0;
		ClientPlayerEntity player = ctx.player();
		if (player == null || ctx.world() == null) {
			return;
		}
		List<TntEntity> entities = ctx.world().getEntitiesByClass(TntEntity.class,
				player.getBoundingBox().expand(64.0), entity -> true);
		int best = Integer.MAX_VALUE;
		for (TntEntity tnt : entities) {
			int fuse = tnt.getFuse();
			if (fuse >= 0 && fuse < best) {
				best = fuse;
				primed = true;
			}
		}
		if (primed) {
			fuseTicks = best;
		}
	}
}
