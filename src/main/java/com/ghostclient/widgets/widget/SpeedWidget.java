package com.ghostclient.widgets.widget;

import com.ghostclient.widgets.WidgetCategory;
import com.ghostclient.widgets.WidgetContext;
import java.util.Locale;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.util.math.Vec3d;

/** Horizontal movement speed in blocks per second. */
public final class SpeedWidget extends SingleLineWidget {
	public SpeedWidget() {
		super("speed", "Speed", "Shows your horizontal speed in blocks per second.",
				WidgetCategory.MOVEMENT, 0.012, 0.2535);
	}

	@Override
	protected void refresh(WidgetContext ctx, TextRenderer tr) {
		ClientPlayerEntity player = ctx.player();
		label = "Speed";
		if (player == null) {
			value = "--";
			return;
		}
		Vec3d velocity = player.getVelocity();
		double blocksPerSecond = Math.sqrt(velocity.x * velocity.x + velocity.z * velocity.z) * 20.0;
		value = String.format(Locale.ROOT, "%.1f b/s", blocksPerSecond);
	}
}
