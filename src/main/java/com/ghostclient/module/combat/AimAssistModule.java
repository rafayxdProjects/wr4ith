package com.ghostclient.module.combat;

import com.ghostclient.keybind.Keybind;
import com.ghostclient.module.Category;
import com.ghostclient.module.CompatStatus;
import com.ghostclient.module.Module;
import com.ghostclient.setting.BoolSetting;
import com.ghostclient.setting.NumberSetting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

/**
 * Smoothly turns the camera toward the nearest target inside a field-of-view cone.
 * It only changes the local viewing rotation and never attacks by itself.
 */
public final class AimAssistModule extends Module {
	private final NumberSetting range = addSetting(
			new NumberSetting("range", "Range", 4.5, 2.0, 6.0, 0.1));
	private final NumberSetting fov = addSetting(
			new NumberSetting("fov", "FOV", 75.0, 10.0, 180.0, 5.0));
	private final NumberSetting speed = addSetting(
			new NumberSetting("speed", "Speed", 5.0, 1.0, 10.0, 0.5));
	private final BoolSetting vertical = addSetting(
			new BoolSetting("vertical", "Vertical Aim", true));
	private final BoolSetting playersOnly = addSetting(
			new BoolSetting("players_only", "Players Only", false));

	public AimAssistModule() {
		super("aim_assist", "AimAssist", "Smoothly turns your view toward a nearby target.",
				Category.COMBAT, Keybind.NONE, CompatStatus.UNTESTED);
	}

	@Override
	public void onTick(MinecraftClient client) {
		ClientPlayerEntity player = client.player;
		ClientWorld world = client.world;
		if (player == null || world == null || client.currentScreen != null) {
			return;
		}
		if (!player.isAlive() || player.isSpectator()) {
			return;
		}
		LivingEntity target = CombatHelper.findTarget(player, world, range.getValue(), playersOnly.getValue());
		if (target == null || !isInsideFov(player, target)) {
			return;
		}
		Vec3d eye = player.getEyePos();
		Vec3d point = target.getEyePos();
		double dx = point.x - eye.x;
		double dy = point.y - eye.y;
		double dz = point.z - eye.z;
		double horizontal = Math.sqrt(dx * dx + dz * dz);
		float targetYaw = (float) (Math.toDegrees(Math.atan2(dz, dx)) - 90.0);
		float targetPitch = (float) (-Math.toDegrees(Math.atan2(dy, horizontal)));
		float step = MathHelper.clamp(speed.getValue().floatValue() * 0.05F, 0.02F, 0.6F);
		float yawDelta = MathHelper.wrapDegrees(targetYaw - player.getYaw());
		player.setYaw(player.getYaw() + yawDelta * step);
		if (vertical.getValue()) {
			float pitchDelta = targetPitch - player.getPitch();
			player.setPitch(MathHelper.clamp(player.getPitch() + pitchDelta * step, -90.0F, 90.0F));
		}
	}

	private boolean isInsideFov(ClientPlayerEntity player, LivingEntity target) {
		Vec3d eye = player.getEyePos();
		Vec3d delta = target.getEyePos().subtract(eye);
		double length = delta.length();
		if (length < 0.05) {
			return true;
		}
		double yaw = Math.toRadians(player.getYaw());
		double pitch = Math.toRadians(player.getPitch());
		double lookX = -Math.sin(yaw) * Math.cos(pitch);
		double lookY = -Math.sin(pitch);
		double lookZ = Math.cos(yaw) * Math.cos(pitch);
		double dot = (delta.x * lookX + delta.y * lookY + delta.z * lookZ) / length;
		double angle = Math.toDegrees(Math.acos(MathHelper.clamp(dot, -1.0, 1.0)));
		return angle <= fov.getValue() * 0.5;
	}
}
