package com.ghostclient.widgets.widget;

import com.ghostclient.GhostClient;
import com.ghostclient.widgets.WidgetCategory;
import com.ghostclient.widgets.WidgetContext;
import com.ghostclient.widgets.WidgetManager;
import com.ghostclient.widgets.WidgetRenderer;
import net.minecraft.client.font.TextRenderer;

/** Kills made by the local player during this game session. */
public final class KillCounterWidget extends SingleLineWidget {
	public KillCounterWidget() {
		super("kill_counter", "Kill Counter", "Counts your kills in this game session.",
				WidgetCategory.COMBAT, 0.988, 0.779);
	}

	@Override
	protected void refresh(WidgetContext ctx, TextRenderer tr) {
		GhostClient ghost = GhostClient.get();
		WidgetManager manager = ghost == null ? null : ghost.getWidgetManager();
		int kills = manager == null ? 0 : manager.getSessionKills();
		label = "Kills";
		value = String.valueOf(kills);
		valueColor = kills > 0 ? ctx.accent() : WidgetRenderer.TEXT_DIM;
	}
}
