package com.ghostclient.widgets.widget;

import com.ghostclient.widgets.Widget;
import com.ghostclient.widgets.WidgetCanvas;
import com.ghostclient.widgets.WidgetCategory;
import com.ghostclient.widgets.WidgetContext;
import com.ghostclient.widgets.WidgetRenderer;
import net.minecraft.client.font.TextRenderer;

/** Compact single-line widget: dim label, then a bright value. */
public abstract class SingleLineWidget extends Widget {
	protected String label = "";
	protected String value = "";
	protected int valueColor = WidgetRenderer.TEXT;

	protected SingleLineWidget(String id, String name, String description, WidgetCategory category,
			double defaultX, double defaultY) {
		super(id, name, description, category, defaultX, defaultY, 1.0F, true);
	}

	protected abstract void refresh(WidgetContext ctx, TextRenderer tr);

	@Override
	public final void update(WidgetContext ctx) {
		label = "";
		value = "";
		valueColor = WidgetRenderer.TEXT;
		present = true;
		refresh(ctx, ctx.textRenderer());
		if (label.isEmpty() && value.isEmpty()) {
			present = false;
			width = 0;
			height = 0;
			return;
		}
		TextRenderer tr = ctx.textRenderer();
		int w = WidgetRenderer.PAD_LEFT + WidgetRenderer.PAD_RIGHT;
		if (!label.isEmpty()) {
			w += tr.getWidth(label) + (value.isEmpty() ? 0 : 6);
		}
		w += tr.getWidth(value);
		width = w;
		height = tr.fontHeight + WidgetRenderer.PAD_Y * 2;
	}

	@Override
	public final void draw(WidgetCanvas canvas) {
		canvas.panel(width, height, 5, true);
		int x = WidgetRenderer.PAD_LEFT;
		int y = WidgetRenderer.PAD_Y;
		if (!label.isEmpty()) {
			canvas.text(label, x, y, WidgetRenderer.TEXT_DIM);
			x += canvas.width(label) + 6;
		}
		canvas.text(value, x, y, valueColor);
	}
}
