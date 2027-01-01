package com.ghostclient.module.misc;

import com.ghostclient.event.Render2DEvent;
import com.ghostclient.gui.GuiTheme;
import com.ghostclient.keybind.Keybind;
import com.ghostclient.module.Category;
import com.ghostclient.module.CompatStatus;
import com.ghostclient.module.Module;
import com.ghostclient.render.RenderMatrices;
import com.ghostclient.setting.BoolSetting;
import com.ghostclient.setting.NumberSetting;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.world.ClientWorld;

/** Shows the world day and time and the real clock in a small overlay panel. */
public final class WorldTimeModule extends Module {
	private static final DateTimeFormatter HOURS_24 = DateTimeFormatter.ofPattern("HH:mm", Locale.ROOT);
	private static final DateTimeFormatter HOURS_12 = DateTimeFormatter.ofPattern("hh:mm a", Locale.ROOT);

	private final BoolSetting showWorld = addSetting(
			new BoolSetting("show_world", "Show World Time", true));
	private final BoolSetting showReal = addSetting(
			new BoolSetting("show_real", "Show Real Time", true));
	private final BoolSetting twentyFour = addSetting(
			new BoolSetting("twenty_four", "24-Hour Clock", true));
	private final NumberSetting posX = addSetting(
			new NumberSetting("x", "Panel X", 6.0, 0.0, 2000.0, 2.0));
	private final NumberSetting posY = addSetting(
			new NumberSetting("y", "Panel Y", 6.0, 0.0, 2000.0, 2.0));

	public WorldTimeModule() {
		super("world_time", "WorldTime", "Shows the world day and time and the real clock.",
				Category.MISC, Keybind.NONE, CompatStatus.UNTESTED);
	}

	@Override
	public void onRender2D(Render2DEvent event) {
		if (!RenderMatrices.isReady() || event.context() == null) {
			return;
		}
		MinecraftClient client = MinecraftClient.getInstance();
		ClientPlayerEntity player = client == null ? null : client.player;
		ClientWorld world = client == null ? null : client.world;
		if (player == null || world == null) {
			return;
		}
		List<String[]> rows = new ArrayList<>();
		if (showWorld.getValue()) {
			long timeOfDay = Math.floorMod(world.getTimeOfDay(), 24000L);
			long day = Math.floorDiv(world.getTimeOfDay(), 24000L);
			long hours = (timeOfDay / 1000L + 6L) % 24L;
			long minutes = (timeOfDay % 1000L) * 60L / 1000L;
			rows.add(new String[]{"World", "Day " + day + "  " + formatClock((int) hours, (int) minutes, twentyFour.getValue())});
		}
		if (showReal.getValue()) {
			LocalTime now = LocalTime.now();
			rows.add(new String[]{"Real", now.format(twentyFour.getValue() ? HOURS_24 : HOURS_12)});
		}
		if (rows.isEmpty()) {
			return;
		}
		TextRenderer tr = client.textRenderer;
		DrawContext context = event.context();
		int width = tr.getWidth("World");
		int valueWidth = 0;
		for (String[] row : rows) {
			valueWidth = Math.max(valueWidth, tr.getWidth(row[1]));
		}
		width = Math.max(104, tr.getWidth("World") + 8 + valueWidth + 18);
		int height = 16 + rows.size() * 10 + 5;
		int x = (int) Math.round(posX.getValue());
		int y = (int) Math.round(posY.getValue());
		GuiTheme.roundedBox(context, x, y, width, height, 6,
				GuiTheme.alpha(GuiTheme.PANEL_BG, 0.88F), GuiTheme.alpha(GuiTheme.PANEL_BORDER, 0.9F));
		context.drawText(tr, "Time", x + 8, y + 5, GuiTheme.ACCENT, false);
		int lineY = y + 17;
		for (String[] row : rows) {
			context.drawText(tr, row[0], x + 8, lineY, GuiTheme.TEXT_DIM, false);
			int valueX = x + width - 8 - tr.getWidth(row[1]);
			int labelEnd = x + 8 + tr.getWidth(row[0]) + 6;
			if (valueX < labelEnd) {
				valueX = labelEnd;
			}
			context.drawText(tr, row[1], valueX, lineY, GuiTheme.TEXT, false);
			lineY += 10;
		}
	}

	private static String formatClock(int hours, int minutes, boolean twentyFour) {
		if (twentyFour) {
			return String.format(Locale.ROOT, "%02d:%02d", hours, minutes);
		}
		int hour12 = hours % 12;
		if (hour12 == 0) {
			hour12 = 12;
		}
		return String.format(Locale.ROOT, "%02d:%02d %s", hour12, minutes, hours < 12 ? "AM" : "PM");
	}
}
