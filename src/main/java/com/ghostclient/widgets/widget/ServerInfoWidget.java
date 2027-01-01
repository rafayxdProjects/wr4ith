package com.ghostclient.widgets.widget;

import com.ghostclient.widgets.WidgetCategory;
import com.ghostclient.widgets.WidgetContext;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.network.ClientPlayNetworkHandler;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.client.network.ServerInfo;

/** Shows the current server address and your latency. */
public final class ServerInfoWidget extends SingleLineWidget {
	public ServerInfoWidget() {
		super("server_info", "Server Info", "Shows the server address and your latency.",
				WidgetCategory.SYSTEM, 0.30, 0.85);
	}

	@Override
	protected void refresh(WidgetContext ctx, TextRenderer tr) {
		label = "Server";
		if (ctx.client() == null || ctx.player() == null) {
			value = "--";
			return;
		}
		ServerInfo server = ctx.client().getCurrentServerEntry();
		String address = server == null ? "Singleplayer" : server.address;
		if (address.length() > 20) {
			address = address.substring(0, 19) + ".";
		}
		int ping = 0;
		ClientPlayNetworkHandler handler = ctx.client().getNetworkHandler();
		if (handler != null) {
			PlayerListEntry entry = handler.getPlayerListEntry(ctx.player().getUuid());
			if (entry != null) {
				ping = Math.max(0, entry.getLatency());
			}
		}
		value = address + " " + ping + "ms";
	}
}
