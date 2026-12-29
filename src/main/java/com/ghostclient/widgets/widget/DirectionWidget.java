package com.ghostclient.widgets.widget;

import com.ghostclient.widgets.WidgetCategory;
import com.ghostclient.widgets.WidgetContext;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.network.ClientPlayerEntity;

/** Horizontal facing direction. */
public final class DirectionWidget extends SingleLineWidget {
	public DirectionWidget() {
		super("direction", "Direction", "Shows the direction you are facing.",
				WidgetCategory.PLAYER, 0.012, 0.0925);
	}

	@Override
	protected void refresh(WidgetContext ctx, TextRenderer tr) {
		ClientPlayerEntity player = ctx.player();
		label = "Facing";
		if (player == null) {
			value = "--";
			return;
		}
		value = switch (player.getHorizontalFacing()) {
			case NORTH -> "North";
			case SOUTH -> "South";
			case WEST -> "West";
			case EAST -> "East";
			default -> "?";
		};
	}
}
