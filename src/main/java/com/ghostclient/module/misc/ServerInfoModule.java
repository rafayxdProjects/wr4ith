package com.ghostclient.module.misc;

import com.ghostclient.event.Render2DEvent;
import com.ghostclient.gui.GuiTheme;
import com.ghostclient.keybind.Keybind;
import com.ghostclient.module.Category;
import com.ghostclient.module.Module;
import com.ghostclient.render.RenderMatrices;
import com.ghostclient.setting.BoolSetting;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.ClientPlayNetworkHandler;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.client.network.ServerInfo;
import net.minecraft.client.util.Window;

/** Shows server address, latency and player count in a small overlay panel. */
public final class ServerInfoModule extends Module {
	private final BoolSetting showAddress = addSetting(
			new BoolSetting("show_address", "Show Address", true));
	private final BoolSetting showPing = addSetting(
			new BoolSetting("show_ping", "Show Ping", true));
	private final BoolSetting showPlayers = addSetting(
			new BoolSetting("show_players", "Show Players", true));

	public ServerInfoModule() {
		super("server_info", "ServerInfo", "Shows server address, ping and player count.",
				Category.MISC, Keybind.NONE);
	}

	@Override
	public void onRender2D(Render2DEvent event) {
		if (!RenderMatrices.isReady()) {
			return;
		}
		MinecraftClient client = MinecraftClient.getInstance();
		if (client == null || client.player == null || client.world == null || event.context() == null) {
			return;
		}
		ClientPlayerEntity player = client.player;
		ClientPlayNetworkHandler handler = client.getNetworkHandler();
		List<String> labels = new ArrayList<>();
		List<String> values = new ArrayList<>();
		if (showAddress.getValue()) {
			ServerInfo server = client.getCurrentServerEntry();
			String address = server == null ? "Singleplayer"
					: (server.address == null || server.address.isBlank() ? "Unknown" : server.address);
			labels.add("Server");
			values.add(address);
		}
		if (showPing.getValue()) {
			String ping = "--";
			if (handler != null) {
				PlayerListEntry entry = handler.getPlayerListEntry(player.getUuid());
				if (entry != null) {
					ping = entry.getLatency() + " ms";
				}
			}
			labels.add("Ping");
			values.add(ping);
		}
		if (showPlayers.getValue()) {
			String count = handler == null ? "--" : String.valueOf(handler.getPlayerList().size());
			labels.add("Players");
			values.add(count);
		}
		if (labels.isEmpty()) {
			return;
		}
		TextRenderer tr = client.textRenderer;
		int contentW = tr.getWidth("Server");
		for (int i = 0; i < labels.size(); i++) {
			int labelW = tr.getWidth(labels.get(i));
			int valueW = tr.getWidth(values.get(i));
			contentW = Math.max(contentW, Math.max(labelW + 8 + valueW, tr.getWidth(values.get(i))));
		}
		int width = Math.max(96, contentW + 18);
		int height = 16 + labels.size() * 10 + 5;
		Window window = client.getWindow();
		int x = 8;
		int y = Math.max(4, window.getScaledHeight() - height - 8);
		DrawContext context = event.context();
		GuiTheme.roundedBox(context, x, y, width, height, 6,
				GuiTheme.alpha(GuiTheme.PANEL_BG, 0.88F), GuiTheme.alpha(GuiTheme.PANEL_BORDER, 0.9F));
		context.drawText(tr, "Server", x + 8, y + 5, GuiTheme.ACCENT, false);
		int lineY = y + 17;
		for (int i = 0; i < labels.size(); i++) {
			context.drawText(tr, labels.get(i), x + 8, lineY, GuiTheme.TEXT_DIM, false);
			String value = values.get(i);
			int valueX = x + width - 8 - tr.getWidth(value);
			int labelEnd = x + 8 + tr.getWidth(labels.get(i)) + 6;
			if (valueX < labelEnd) {
				valueX = labelEnd;
			}
			context.drawText(tr, value, valueX, lineY, GuiTheme.TEXT, false);
			lineY += 10;
		}
	}
}
