package com.ghostclient.module.combat;

import com.ghostclient.keybind.Keybind;
import com.ghostclient.module.Category;
import com.ghostclient.module.CompatStatus;
import com.ghostclient.module.Module;
import com.ghostclient.setting.NumberSetting;
import net.minecraft.util.math.Vec3d;

/**
 * Scales the knockback velocity that the server sends for the local player. It only
 * changes the local velocity prediction; no packet is changed or cancelled. A server
 * that measures knockback can still correct the player position.
 */
public final class VelocityModule extends Module {
	private final NumberSetting horizontal = addSetting(
			new NumberSetting("horizontal", "Horizontal %", 0.0, 0.0, 100.0, 5.0));
	private final NumberSetting vertical = addSetting(
			new NumberSetting("vertical", "Vertical %", 100.0, 0.0, 100.0, 5.0));

	public VelocityModule() {
		super("velocity", "Velocity", "Reduces knockback. Servers may reject this.",
				Category.COMBAT, Keybind.NONE, CompatStatus.UNTESTED);
	}

	/** Called by the mixin for knockback on the local player. */
	public Vec3d modifyKnockback(Vec3d velocity) {
		if (!isEnabled() || velocity == null) {
			return velocity;
		}
		double h = horizontal.getValue() / 100.0;
		double v = vertical.getValue() / 100.0;
		return new Vec3d(velocity.x * h, velocity.y * v, velocity.z * h);
	}
}
