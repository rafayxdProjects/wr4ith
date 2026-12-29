package com.ghostclient.widgets.widget;

import com.ghostclient.widgets.WidgetCategory;
import com.ghostclient.widgets.WidgetContext;
import com.ghostclient.widgets.WidgetRenderer;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.util.math.Vec3d;

/** Direction of travel, separate from where the camera looks. */
public final class MovementDirectionWidget extends SingleLineWidget {
	private static final String[] NAMES = {
			"North", "North-East", "East", "South-East", "South", "South-West", "West", "North-West"
	};

	public MovementDirectionWidget() {
		super("movement_direction", "Movement Direction", "Shows the direction you are moving.",
				WidgetCategory.MOVEMENT, 0.012, 0.334);
	}

	@Override
	protected void refresh(WidgetContext ctx, TextRenderer tr) {
		ClientPlayerEntity player = ctx.player();
		label = "Moving";
		if (player == null) {
			value = "--";
			return;
		}
		Vec3d velocity = player.getVelocity();
		double horizontal = Math.sqrt(velocity.x * velocity.x + velocity.z * velocity.z);
		if (horizontal < 0.03) {
			value = "Idle";
			valueColor = WidgetRenderer.TEXT_MUTED;
			return;
		}
		double angle = Math.toDegrees(Math.atan2(velocity.x, -velocity.z));
		int index = Math.floorMod((int) Math.round(angle / 45.0), NAMES.length);
		value = NAMES[index];
	}
}
