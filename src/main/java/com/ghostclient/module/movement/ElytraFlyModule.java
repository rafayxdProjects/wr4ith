package com.ghostclient.module.movement;

import com.ghostclient.keybind.Keybind;
import com.ghostclient.module.Category;
import com.ghostclient.module.CompatStatus;
import com.ghostclient.module.Module;
import com.ghostclient.setting.BoolSetting;
import com.ghostclient.setting.NumberSetting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.math.Vec3d;

/**
 * Reduces the fall rate while gliding and gives a gentle boost while you hold jump.
 * It only changes your own glide velocity and never sends extra packets.
 */
public final class ElytraFlyModule extends Module {
	private final BoolSetting glide = addSetting(
			new BoolSetting("glide", "Slow Glide", true));
	private final NumberSetting boost = addSetting(
			new NumberSetting("boost", "Jump Boost", 0.08, 0.0, 0.3, 0.02));

	public ElytraFlyModule() {
		super("elytra_fly", "ElytraFly", "Glides slower and boosts gently while holding jump.",
				Category.MOVEMENT, Keybind.NONE, CompatStatus.UNTESTED);
	}

	@Override
	public void onTick(MinecraftClient client) {
		ClientPlayerEntity player = client.player;
		ClientWorld world = client.world;
		if (player == null || world == null || !player.isAlive() || !player.isGliding()) {
			return;
		}
		Vec3d velocity = player.getVelocity();
		double vx = velocity.x;
		double vy = velocity.y;
		double vz = velocity.z;
		if (glide.getValue() && vy < -0.1) {
			vy = -0.1;
		}
		if (boost.getValue() > 0.0 && client.currentScreen == null && client.options.jumpKey.isPressed()) {
			double yaw = Math.toRadians(player.getYaw());
			double pitch = Math.toRadians(player.getPitch());
			vx += -Math.sin(yaw) * Math.cos(pitch) * boost.getValue();
			vy += -Math.sin(pitch) * boost.getValue();
			vz += Math.cos(yaw) * Math.cos(pitch) * boost.getValue();
			double horizontal = Math.sqrt(vx * vx + vz * vz);
			if (horizontal > 1.5) {
				double scale = 1.5 / horizontal;
				vx *= scale;
				vz *= scale;
			}
			if (vy > 0.5) {
				vy = 0.5;
			}
		}
		player.setVelocity(vx, vy, vz);
	}
}
