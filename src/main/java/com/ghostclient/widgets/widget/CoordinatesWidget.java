package com.ghostclient.widgets.widget;

import com.ghostclient.widgets.WidgetCategory;
import com.ghostclient.widgets.WidgetContext;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.network.ClientPlayerEntity;

/** Block coordinates of the local player. */
public final class CoordinatesWidget extends SingleLineWidget {
	public CoordinatesWidget() {
		super("coordinates", "Coordinates", "Shows your block X, Y and Z position.",
				WidgetCategory.PLAYER, 0.012, 0.012);
	}

	@Override
	protected void refresh(WidgetContext ctx, TextRenderer tr) {
		ClientPlayerEntity player = ctx.player();
		label = "XYZ";
		if (player == null) {
			value = "--";
			return;
		}
		value = player.getBlockX() + ", " + player.getBlockY() + ", " + player.getBlockZ();
	}
}
