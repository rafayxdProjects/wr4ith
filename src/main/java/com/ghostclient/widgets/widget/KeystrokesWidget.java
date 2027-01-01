package com.ghostclient.widgets.widget;

import com.ghostclient.widgets.Widget;
import com.ghostclient.widgets.WidgetCanvas;
import com.ghostclient.widgets.WidgetCategory;
import com.ghostclient.widgets.WidgetContext;
import com.ghostclient.widgets.WidgetRenderer;
import net.minecraft.client.option.GameOptions;

/** Shows movement keys and mouse buttons that are pressed right now. */
public final class KeystrokesWidget extends Widget {
	private static final int KEY = 14;
	private static final int GAP = 2;
	private static final int CELL = 0xFF20232A;

	private boolean up;
	private boolean down;
	private boolean left;
	private boolean right;
	private boolean jump;
	private boolean attack;
	private boolean use;

	public KeystrokesWidget() {
		super("keystrokes", "Keystrokes", "Shows the movement keys and mouse buttons you are pressing.",
				WidgetCategory.MOVEMENT, 0.30, 0.92, 1.0F, true);
	}

	@Override
	public void update(WidgetContext ctx) {
		if (ctx.isPreview() || ctx.client() == null || ctx.client().options == null) {
			up = true;
			down = false;
			left = false;
			right = true;
			jump = false;
			attack = false;
			use = true;
		} else {
			GameOptions options = ctx.client().options;
			up = options.forwardKey.isPressed();
			down = options.backKey.isPressed();
			left = options.leftKey.isPressed();
			right = options.rightKey.isPressed();
			jump = options.jumpKey.isPressed();
			attack = options.attackKey.isPressed();
			use = options.useKey.isPressed();
		}
		width = WidgetRenderer.PAD_LEFT + WidgetRenderer.PAD_RIGHT + KEY * 3 + GAP * 2;
		height = WidgetRenderer.PAD_Y * 2 + KEY * 4 + GAP * 3 + 2;
		present = true;
	}

	@Override
	public void draw(WidgetCanvas canvas) {
		canvas.panel(width, height, 6, true);
		int x = WidgetRenderer.PAD_LEFT;
		int y = WidgetRenderer.PAD_Y;
		drawKey(canvas, x + KEY + GAP, y, KEY, KEY, "W", up);
		drawKey(canvas, x, y + KEY + GAP, KEY, KEY, "A", left);
		drawKey(canvas, x + KEY + GAP, y + KEY + GAP, KEY, KEY, "S", down);
		drawKey(canvas, x + (KEY + GAP) * 2, y + KEY + GAP, KEY, KEY, "D", right);
		int mouseY = y + (KEY + GAP) * 2;
		drawKey(canvas, x, mouseY, KEY * 1.5F - 1, KEY, "LMB", attack);
		drawKey(canvas, x + KEY * 1.5F + 1, mouseY, KEY * 1.5F - 1, KEY, "RMB", use);
		int spaceY = mouseY + KEY + GAP + 2;
		drawKey(canvas, x, spaceY, KEY * 3 + GAP * 2, KEY, "SPACE", jump);
	}

	private void drawKey(WidgetCanvas canvas, float fx, int y, float fw, int h, String label, boolean pressed) {
		int x = Math.round(fx);
		int w = Math.round(fw);
		int color = pressed ? canvas.accent() : CELL;
		canvas.rounded(x, y, w, h, 2, color);
		int textX = x + (w - canvas.width(label)) / 2;
		int textY = y + (h - canvas.fontHeight()) / 2;
		canvas.text(label, textX, textY, pressed ? 0xFF0E0F11 : WidgetRenderer.TEXT);
	}
}
