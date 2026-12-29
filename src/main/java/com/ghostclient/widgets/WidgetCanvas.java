package com.ghostclient.widgets;

import com.ghostclient.gui.GuiTheme;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.item.ItemStack;

/**
 * Drawing surface passed to a widget. All coordinates are local to the widget origin
 * (0,0); the caller applies position and scale with the matrix stack.
 */
public final class WidgetCanvas {
	private final DrawContext context;
	private final TextRenderer tr;
	private final WidgetStyle style;
	private final int accent;
	private final float alpha;
	private final float background;

	public WidgetCanvas(DrawContext context, TextRenderer tr, WidgetStyle style, int accent, float alpha,
			float background) {
		this.context = context;
		this.tr = tr;
		this.style = style;
		this.accent = accent;
		this.alpha = alpha;
		this.background = background;
	}

	public int accent() {
		return accent;
	}

	public float alpha() {
		return alpha;
	}

	public int fontHeight() {
		return tr.fontHeight;
	}

	public int width(String text) {
		return tr.getWidth(text);
	}

	public void panel(int w, int h, int radius, boolean accentBar) {
		WidgetRenderer.panel(context, w, h, style, accent, alpha, background, accentBar, radius);
	}

	public void text(String text, int x, int y, int color) {
		if (text == null || text.isEmpty() || alpha <= 0.001F) {
			return;
		}
		context.drawText(tr, text, x, y, WidgetRenderer.alpha(color, alpha), true);
	}

	public void bar(int x, int y, int w, int h, float fraction, int fill, int track) {
		WidgetRenderer.bar(context, x, y, w, h, fraction, WidgetRenderer.alpha(fill, alpha),
				WidgetRenderer.alpha(track, alpha));
	}

	public void item(ItemStack stack, int x, int y) {
		if (stack != null && !stack.isEmpty() && alpha > 0.05F) {
			context.drawItem(stack, x, y);
		}
	}

	public void fill(int x, int y, int w, int h, int color) {
		GuiTheme.fill(context, x, y, w, h, WidgetRenderer.alpha(color, alpha));
	}

	public void rounded(int x, int y, int w, int h, int radius, int color) {
		GuiTheme.roundedFill(context, x, y, w, h, radius, WidgetRenderer.alpha(color, alpha));
	}
}
