package com.ghostclient.widgets.widget;

import com.ghostclient.widgets.WidgetCategory;
import com.ghostclient.widgets.WidgetContext;
import com.ghostclient.widgets.WidgetRenderer;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.item.Items;

/** Totems of Undying in the inventory and offhand. */
public final class TotemCounterWidget extends SingleLineWidget {
	public TotemCounterWidget() {
		super("totem_counter", "Totem Counter", "Counts the Totems of Undying you carry.",
				WidgetCategory.COMBAT, 0.988, 0.536);
	}

	@Override
	protected void refresh(WidgetContext ctx, TextRenderer tr) {
		label = "Totems";
		ClientPlayerEntity player = ctx.player();
		if (player == null) {
			value = "--";
			return;
		}
		int totems = WidgetRenderer.countItems(player, Items.TOTEM_OF_UNDYING);
		value = String.valueOf(totems);
		valueColor = totems > 0 ? ctx.accent() : WidgetRenderer.AMBER;
	}
}
