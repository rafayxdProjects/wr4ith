package com.ghostclient.widgets.widget;

import com.ghostclient.widgets.WidgetCategory;
import com.ghostclient.widgets.WidgetContext;
import com.ghostclient.widgets.WidgetRenderer;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.network.ClientPlayNetworkHandler;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.network.PlayerListEntry;

/** Server latency of the local player. */
public final class PingWidget extends SingleLineWidget {
	public PingWidget() {
		super("ping", "Ping", "Shows your server latency in milliseconds.", WidgetCategory.SYSTEM, 0.988, 0.0925);
	}

	@Override
	protected void refresh(WidgetContext ctx, TextRenderer tr) {
		label = "Ping";
		ClientPlayerEntity player = ctx.player();
		ClientPlayNetworkHandler handler = ctx.client().getNetworkHandler();
		if (player == null || handler == null) {
			value = "--";
			return;
		}
		PlayerListEntry entry = handler.getPlayerListEntry(player.getUuid());
		if (entry == null) {
			value = "--";
			return;
		}
		int ping = entry.getLatency();
		value = ping + " ms";
		if (ping >= 150) {
			valueColor = WidgetRenderer.AMBER;
		}
	}
}
