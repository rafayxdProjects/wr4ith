package com.ghostclient.widgets.widget;

import com.ghostclient.widgets.WidgetCategory;
import com.ghostclient.widgets.WidgetContext;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import net.minecraft.client.font.TextRenderer;

/** Local real-world time, formatted once per second. */
public final class ClockWidget extends SingleLineWidget {
	private static final DateTimeFormatter FORMAT = DateTimeFormatter.ofPattern("HH:mm", Locale.ROOT);
	private static long cachedSecond = -1L;
	private static String cachedText = "00:00";

	public ClockWidget() {
		super("clock", "Clock", "Shows your local time.", WidgetCategory.SYSTEM, 0.988, 0.173);
	}

	@Override
	protected void refresh(WidgetContext ctx, TextRenderer tr) {
		long second = System.currentTimeMillis() / 1000L;
		if (second != cachedSecond) {
			cachedSecond = second;
			cachedText = LocalTime.now().format(FORMAT);
		}
		label = "Time";
		value = cachedText;
	}
}
