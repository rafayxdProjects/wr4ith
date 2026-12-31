package com.ghostclient.module.fun;

import com.ghostclient.fun.Fx;
import com.ghostclient.keybind.Keybind;
import com.ghostclient.module.Category;
import com.ghostclient.module.Module;
import com.ghostclient.setting.ModeSetting;
import com.ghostclient.setting.NumberSetting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.particle.ParticleEffect;
import net.minecraft.particle.ParticleTypes;

/** Spawns a client-side spinning particle effect around the local player. */
public final class SpinBotModule extends Module {
	private final ModeSetting mode = addSetting(
			new ModeSetting("mode", "Mode", "Orbit", "Orbit", "Spiral", "Ring"));
	private final NumberSetting radius = addSetting(
			new NumberSetting("radius", "Radius", 1.2, 0.4, 4.0, 0.1));
	private final NumberSetting speed = addSetting(
			new NumberSetting("speed", "Speed", 2.0, 0.5, 6.0, 0.1));
	private final NumberSetting height = addSetting(
			new NumberSetting("height", "Height", 1.0, 0.0, 3.0, 0.1));
	private final NumberSetting density = addSetting(
			new NumberSetting("density", "Particles", 3.0, 1.0, 8.0, 1.0));

	private float angle;

	public SpinBotModule() {
		super("spinbot", "SpinBot", "Spawns a client-side spinning particle effect around you.",
				Category.FUN, Keybind.NONE);
	}

	@Override
	protected void onEnabled() {
		angle = 0.0F;
	}

	@Override
	protected void onDisabled() {
		angle = 0.0F;
	}

	@Override
	public void onWorldChange(ClientWorld world) {
		angle = 0.0F;
	}

	@Override
	public void onTick(MinecraftClient client) {
		ClientPlayerEntity player = client.player;
		if (player == null || client.world == null) {
			return;
		}
		angle += (float) (speed.getValue() * 0.08);
		int count = Math.max(1, (int) Math.round(density.getValue()));
		double baseRadius = radius.getValue();
		double baseHeight = height.getValue();
		String selected = mode.getValue();
		ParticleEffect effect = switch (selected) {
			case "Spiral" -> ParticleTypes.ENCHANT;
			case "Ring" -> ParticleTypes.FIREWORK;
			default -> ParticleTypes.END_ROD;
		};
		for (int i = 0; i < count; i++) {
			double theta = angle + i * Math.PI * 2.0 / count;
			double r = baseRadius;
			double y = player.getY() + baseHeight;
			if ("Spiral".equals(selected)) {
				r *= 0.65 + 0.35 * Math.cos(theta * 0.5);
				y += Math.sin(theta * 2.0) * 0.25;
			} else if ("Ring".equals(selected)) {
				y += Math.sin(theta * 3.0) * 0.08;
			}
			double x = player.getX() + Math.cos(theta) * r;
			double z = player.getZ() + Math.sin(theta) * r;
			Fx.particle(client, effect, x, y, z, 0.0, 0.01, 0.0);
		}
	}
}
