package com.ghostclient.widgets.widget;

import com.ghostclient.widgets.WidgetCategory;
import com.ghostclient.widgets.WidgetContext;
import com.ghostclient.widgets.WidgetRenderer;
import net.minecraft.client.font.TextRenderer;

/** Current frames per second. */
public final class FpsWidget extends SingleLineWidget {
	public FpsWidget() {
		super("fps", "FPS", "Shows your current frames per second.", WidgetCategory.SYSTEM, 0.988, 0.012);
	}

	@Override
	protected void refresh(WidgetContext ctx, TextRenderer tr) {
		int fps = ctx.client().getCurrentFps();
		label = "FPS";
		value = String.valueOf(fps);
		if (fps >= 60) {
			valueColor = ctx.accent();
		} else if (fps >= 30) {
			valueColor = WidgetRenderer.AMBER;
		} else {
			valueColor = WidgetRenderer.TEXT_DIM;
		}
	}
}
