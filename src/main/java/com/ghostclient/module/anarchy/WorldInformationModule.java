package com.ghostclient.module.anarchy;

import com.ghostclient.GhostClient;
import com.ghostclient.event.Render2DEvent;
import com.ghostclient.gui.GuiTheme;
import com.ghostclient.keybind.Keybind;
import com.ghostclient.module.Category;
import com.ghostclient.module.Module;
import com.ghostclient.setting.BoolSetting;
import com.ghostclient.setting.ModeSetting;
import com.ghostclient.widgets.WidgetRenderer;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.util.Window;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.math.Vec3d;

/**
 * Compact world information panel: biome, direction, dimension, coordinates, time,
 * light level and speed. Position and each line can be configured.
 */
public final class WorldInformationModule extends Module {
	private static final int PANEL_BG = 0xD90D0F13;
	private static final int PANEL_BORDER = 0xFF252932;
	private static final int TEXT = 0xFFF2F4F8;
	private static final int DIM = 0xFF9AA2AE;
	private static final int ACCENT = 0xFFE7EAF0;

	private final ModeSetting position = addSetting(
			new ModeSetting("position", "Position", "Top Left", "Top Left", "Top Right", "Bottom Left", "Bottom Right"));
	private final BoolSetting background = addSetting(
			new BoolSetting("background", "Background", true));
	private final BoolSetting biome = addSetting(
			new BoolSetting("biome", "Biome", true));
	private final BoolSetting direction = addSetting(
			new BoolSetting("direction", "Direction", true));
	private final BoolSetting dimension = addSetting(
			new BoolSetting("dimension", "Dimension", true));
	private final BoolSetting coordinates = addSetting(
			new BoolSetting("coordinates", "Coordinates", true));
	private final BoolSetting time = addSetting(
			new BoolSetting("time", "Time", true));
	private final BoolSetting light = addSetting(
			new BoolSetting("light", "Light Level", false));
	private final BoolSetting speed = addSetting(
			new BoolSetting("speed", "Speed", false));

	public WorldInformationModule() {
		super("world_information", "World Information",
				"Shows biome, direction, dimension, coordinates, time and more in one panel.",
				Category.ANARCHY, Keybind.NONE);
	}

	@Override
	public void onRender2D(Render2DEvent event) {
		MinecraftClient client = MinecraftClient.getInstance();
		ClientPlayerEntity player = client.player;
		ClientWorld world = client.world;
		if (player == null || world == null) {
			return;
		}
		if (GhostClient.get() != null && GhostClient.get().getClientSettings() != null
				&& !GhostClient.get().getClientSettings().isHudEnabled()) {
			return;
		}
		List<String[]> lines = new ArrayList<>();
		if (biome.getValue()) {
			String path = world.getBiome(player.getBlockPos()).getKey()
					.map(key -> key.getValue().getPath()).orElse("Unknown");
			lines.add(new String[]{"Biome", WidgetRenderer.prettify(path)});
		}
		if (direction.getValue()) {
			String facing = switch (player.getHorizontalFacing()) {
				case NORTH -> "North";
				case SOUTH -> "South";
				case WEST -> "West";
				case EAST -> "East";
				default -> "?";
			};
			lines.add(new String[]{"Facing", facing});
		}
		if (dimension.getValue()) {
			lines.add(new String[]{"Dimension",
					WidgetRenderer.prettify(world.getRegistryKey().getValue().getPath())});
		}
		if (coordinates.getValue()) {
			lines.add(new String[]{"XYZ", player.getBlockX() + ", " + player.getBlockY() + ", " + player.getBlockZ()});
		}
		if (time.getValue()) {
			long timeOfDay = world.getTimeOfDay();
			long day = timeOfDay / 24000L;
			long ticks = Math.floorMod(timeOfDay, 24000L);
			long totalMinutes = (ticks / 1000L + 6L) * 60L + (ticks % 1000L) * 60L / 1000L;
			long hour = Math.floorMod(totalMinutes / 60L, 24L);
			long minute = totalMinutes % 60L;
			boolean daytime = ticks < 12300L || ticks > 23850L;
			lines.add(new String[]{"Time", String.format(Locale.ROOT, "Day %d, %02d:%02d %s", day, hour, minute,
					daytime ? "Day" : "Night")});
		}
		if (light.getValue()) {
			lines.add(new String[]{"Light", String.valueOf(world.getLightLevel(player.getBlockPos()))});
		}
		if (speed.getValue()) {
			Vec3d velocity = player.getVelocity();
			double blocksPerSecond = Math.sqrt(velocity.x * velocity.x + velocity.z * velocity.z) * 20.0;
			lines.add(new String[]{"Speed", String.format(Locale.ROOT, "%.1f b/s", blocksPerSecond)});
		}
		if (lines.isEmpty()) {
			return;
		}
		TextRenderer tr = client.textRenderer;
		DrawContext context = event.context();
		Window window = client.getWindow();
		int contentW = 0;
		for (String[] line : lines) {
			contentW = Math.max(contentW, tr.getWidth(line[0]) + 8 + tr.getWidth(line[1]));
		}
		int width = contentW + 20;
		int height = 17 + lines.size() * 11 + 5;
		int screenW = window.getScaledWidth();
		int screenH = window.getScaledHeight();
		String pos = position.getValue();
		int x = "Top Right".equals(pos) || "Bottom Right".equals(pos) ? screenW - width - 8 : 8;
		int y = "Bottom Left".equals(pos) || "Bottom Right".equals(pos) ? screenH - height - 8 : 8;
		boolean drawBackground = background.getValue();
		if (drawBackground) {
			GuiTheme.roundedBox(context, x, y, width, height, 5, PANEL_BG, PANEL_BORDER);
			GuiTheme.fill(context, x + 5, y + 6, 2, 8, ACCENT);
		}
		int cursorY = y + 6;
		if (!drawBackground) {
			cursorY = y;
		}
		for (String[] line : lines) {
			int textX = x + (drawBackground ? 11 : 0);
			int textY = cursorY;
			if (!drawBackground) {
				String text = line[0] + " " + line[1];
				context.drawText(tr, text, textX, textY, TEXT, true);
				cursorY += 11;
				continue;
			}
			context.drawText(tr, line[0], textX, textY, DIM, false);
			context.drawText(tr, line[1], x + width - 9 - tr.getWidth(line[1]), textY, TEXT, false);
			cursorY += 11;
		}
	}
}
