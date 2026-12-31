package com.ghostclient.widgets.widget;

import com.ghostclient.widgets.WidgetCategory;
import com.ghostclient.widgets.WidgetContext;
import net.minecraft.client.font.TextRenderer;

/** Time since this game session started. */
public final class SessionInfoWidget extends SingleLineWidget {
	private static final long SESSION_START_MS = System.currentTimeMillis();

	public SessionInfoWidget() {
		super("session_info", "Session Info", "Shows how long this game session has been running.",
				WidgetCategory.SYSTEM, 0.988, 0.334);
	}

	@Override
	protected void refresh(WidgetContext ctx, TextRenderer tr) {
		long seconds = Math.max(0L, (System.currentTimeMillis() - SESSION_START_MS) / 1000L);
		long minutes = seconds / 60L;
		long hours = minutes / 60L;
		label = "Session";
		if (hours > 0L) {
			value = hours + "h " + (minutes % 60L) + "m";
		} else {
			value = minutes + "m";
		}
	}
}
