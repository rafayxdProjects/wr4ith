package com.ghostclient.module.fun;

import com.ghostclient.event.Render2DEvent;
import com.ghostclient.gui.GuiTheme;
import com.ghostclient.keybind.Keybind;
import com.ghostclient.module.Category;
import com.ghostclient.module.Module;
import com.ghostclient.setting.BoolSetting;
import com.ghostclient.setting.NumberSetting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.util.Window;

/**
 * Purely visual connection disruption effect: short glitch bars and a warning label.
 * It never reads or changes network packets, pings or the connection itself.
 */
public final class FakeLagVisualModule extends Module {
	private final NumberSetting interval = addSetting(
			new NumberSetting("interval", "Interval (s)", 8.0, 3.0, 30.0, 1.0));
	private final NumberSetting duration = addSetting(
			new NumberSetting("duration", "Duration (s)", 1.5, 0.5, 5.0, 0.5));
	private final BoolSetting bars = addSetting(
			new BoolSetting("bars", "Glitch Bars", true));
	private final BoolSetting text = addSetting(
			new BoolSetting("text", "Warning Text", true));

	private long nextAtMs;
	private long untilMs;

	public FakeLagVisualModule() {
		super("fake_lag_visual", "FakeLagVisual", "Shows a client-side lag glitch overlay. It does not touch the network.",
				Category.FUN, Keybind.NONE);
	}

	@Override
	protected void onEnabled() {
		nextAtMs = System.currentTimeMillis() + (long) (interval.getValue() * 1000.0);
		untilMs = 0L;
	}

	@Override
	protected void onDisabled() {
		nextAtMs = 0L;
		untilMs = 0L;
	}

	@Override
	public void onTick(MinecraftClient client) {
		long now = System.currentTimeMillis();
		if (nextAtMs == 0L) {
			nextAtMs = now + (long) (interval.getValue() * 1000.0);
			return;
		}
		if (now >= nextAtMs) {
			untilMs = now + (long) (duration.getValue() * 1000.0);
			nextAtMs = untilMs + (long) (interval.getValue() * 1000.0);
		}
	}

	@Override
	public void onRender2D(Render2DEvent event) {
		long now = System.currentTimeMillis();
		if (now > untilMs || now < untilMs - (long) (duration.getValue() * 1000.0)) {
			return;
		}
		MinecraftClient client = MinecraftClient.getInstance();
		if (client == null || client.player == null || client.world == null || event.context() == null) {
			return;
		}
		Window window = client.getWindow();
		int sw = Math.max(1, window.getScaledWidth());
		int sh = Math.max(1, window.getScaledHeight());
		DrawContext context = event.context();
		if (bars.getValue()) {
			for (int i = 0; i < 8; i++) {
				int seed = i * 37 + (int) (now / 90L) * 13;
				int y = Math.floorMod(seed * 53, sh);
				int h = 1 + Math.floorMod(seed, 3);
				int x = Math.floorMod(seed * 31, Math.max(1, sw / 2));
				int w = Math.max(8, Math.floorMod(seed * 17, Math.max(1, sw / 2)));
				context.fill(x, y, Math.min(sw, x + w), Math.min(sh, y + h), 0x40FFFFFF);
			}
			context.fill(0, 0, sw, 2, 0x99FFBE6B);
			context.fill(0, sh - 2, sw, sh, 0x99FFBE6B);
		}
		if (text.getValue()) {
			TextRenderer tr = client.textRenderer;
			String message = "Connection unstable";
			int w = tr.getWidth(message);
			int x = (sw - w) / 2;
			int y = 8;
			GuiTheme.roundedBox(context, x - 8, y - 4, w + 16, tr.fontHeight + 8, 5,
					GuiTheme.alpha(GuiTheme.PANEL_BG, 0.90F), GuiTheme.alpha(GuiTheme.ACCENT, 0.85F));
			context.drawText(tr, message, x, y, GuiTheme.ACCENT, false);
		}
	}
}
