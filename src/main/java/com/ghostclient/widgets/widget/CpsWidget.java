package com.ghostclient.widgets.widget;

import com.ghostclient.widgets.WidgetCategory;
import com.ghostclient.widgets.WidgetContext;
import java.util.ArrayDeque;
import java.util.Deque;
import net.minecraft.client.font.TextRenderer;

/** Clicks per second for the left and right mouse buttons, read from the key bindings. */
public final class CpsWidget extends SingleLineWidget {
	private final Deque<Long> leftClicks = new ArrayDeque<>();
	private final Deque<Long> rightClicks = new ArrayDeque<>();
	private boolean leftWasPressed;
	private boolean rightWasPressed;

	public CpsWidget() {
		super("cps", "CPS", "Shows your left and right clicks per second.", WidgetCategory.COMBAT, 0.988, 0.715);
	}

	@Override
	protected void refresh(WidgetContext ctx, TextRenderer tr) {
		label = "CPS";
		if (ctx.isPreview() || ctx.client() == null || ctx.client().options == null) {
			value = "L 0  R 0";
			return;
		}
		long now = System.nanoTime();
		boolean leftPressed = ctx.client().options.attackKey.isPressed();
		boolean rightPressed = ctx.client().options.useKey.isPressed();
		if (leftPressed && !leftWasPressed) {
			leftClicks.addLast(now);
		}
		if (rightPressed && !rightWasPressed) {
			rightClicks.addLast(now);
		}
		leftWasPressed = leftPressed;
		rightWasPressed = rightPressed;
		prune(leftClicks, now);
		prune(rightClicks, now);
		value = "L " + leftClicks.size() + "  R " + rightClicks.size();
	}

	private static void prune(Deque<Long> clicks, long now) {
		while (!clicks.isEmpty() && now - clicks.peekFirst() > 1_000_000_000L) {
			clicks.removeFirst();
		}
	}
}
