package com.ghostclient.widgets.widget;

import com.ghostclient.widgets.WidgetCategory;
import com.ghostclient.widgets.WidgetContext;
import com.ghostclient.widgets.WidgetRenderer;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.world.ClientWorld;

/** Name of the biome at the player position. */
public final class BiomeWidget extends SingleLineWidget {
	private static final int MAX_TEXT_WIDTH = 104;

	public BiomeWidget() {
		super("biome", "Biome", "Shows the biome you are standing in.",
				WidgetCategory.PLAYER, 0.012, 0.173);
	}

	@Override
	protected void refresh(WidgetContext ctx, TextRenderer tr) {
		ClientPlayerEntity player = ctx.player();
		ClientWorld world = ctx.world();
		label = "Biome";
		if (player == null || world == null) {
			value = "--";
			return;
		}
		String path = world.getBiome(player.getBlockPos()).getKey()
				.map(key -> key.getValue().getPath())
				.orElse("Unknown");
		value = WidgetRenderer.trim(tr, WidgetRenderer.prettify(path), MAX_TEXT_WIDTH);
	}
}
