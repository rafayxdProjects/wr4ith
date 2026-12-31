package com.ghostclient.widgets.widget;

import com.ghostclient.widgets.Widget;
import com.ghostclient.widgets.WidgetCanvas;
import com.ghostclient.widgets.WidgetCategory;
import com.ghostclient.widgets.WidgetContext;

/** A small pixel cat that blinks and moves its tail. Pure decoration. */
public final class CatWidget extends Widget {
	private static final int SIZE_W = 52;
	private static final int SIZE_H = 42;
	private static final int FUR = 0xFF565D69;
	private static final int FUR_DARK = 0xFF3A404A;
	private static final int INNER = 0xFF20232A;
	private static final int NOSE = 0xFFFF8FA8;
	private boolean blink;

	public CatWidget() {
		super("cat", "Cat", "A small animated pixel cat for your HUD.",
				WidgetCategory.FUN, 0.012, 0.34, 1.0F, true);
	}

	@Override
	public void update(WidgetContext ctx) {
		long phase = (System.currentTimeMillis() / 4000L) % 6L;
		blink = phase == 5L;
		width = SIZE_W;
		height = SIZE_H;
		present = true;
	}

	@Override
	public void draw(WidgetCanvas canvas) {
		canvas.panel(width, height, 7, true);
		int ox = 10;
		int oy = 8;
		// Tail, swaying to the right of the body.
		double sway = Math.sin(System.currentTimeMillis() / 420.0) * 2.0;
		int tailX = ox + 30 + (int) Math.round(sway);
		canvas.rounded(tailX, oy + 17, 3, 9, 1, FUR);
		canvas.rounded(tailX + 1, oy + 12, 3, 7, 1, FUR);
		// Ears.
		canvas.fill(ox + 3, oy, 4, 1, FUR);
		canvas.fill(ox + 2, oy + 1, 6, 1, FUR);
		canvas.fill(ox + 1, oy + 2, 8, 1, FUR);
		canvas.fill(ox + 19, oy, 4, 1, FUR);
		canvas.fill(ox + 18, oy + 1, 6, 1, FUR);
		canvas.fill(ox + 17, oy + 2, 8, 1, FUR);
		canvas.fill(ox + 4, oy + 2, 2, 1, NOSE);
		canvas.fill(ox + 20, oy + 2, 2, 1, NOSE);
		// Head.
		canvas.rounded(ox, oy + 3, 26, 20, 7, FUR);
		canvas.rounded(ox + 3, oy + 12, 20, 10, 5, FUR_DARK);
		// Eyes.
		if (blink) {
			canvas.fill(ox + 6, oy + 10, 4, 1, INNER);
			canvas.fill(ox + 16, oy + 10, 4, 1, INNER);
		} else {
			canvas.rounded(ox + 6, oy + 8, 4, 5, 1, canvas.accent());
			canvas.rounded(ox + 16, oy + 8, 4, 5, 1, canvas.accent());
			canvas.fill(ox + 7, oy + 9, 1, 2, INNER);
			canvas.fill(ox + 17, oy + 9, 1, 2, INNER);
		}
		// Nose and mouth.
		canvas.fill(ox + 12, oy + 14, 2, 2, NOSE);
		canvas.fill(ox + 11, oy + 17, 1, 1, INNER);
		canvas.fill(ox + 14, oy + 17, 1, 1, INNER);
		canvas.fill(ox + 12, oy + 17, 2, 1, INNER);
		// Whiskers.
		canvas.fill(ox + 1, oy + 15, 3, 1, 0xFFD7DCE4);
		canvas.fill(ox + 1, oy + 18, 3, 1, 0xFFD7DCE4);
		canvas.fill(ox + 22, oy + 15, 3, 1, 0xFFD7DCE4);
		canvas.fill(ox + 22, oy + 18, 3, 1, 0xFFD7DCE4);
	}
}
