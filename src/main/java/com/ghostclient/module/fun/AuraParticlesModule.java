package com.ghostclient.module.fun;

import com.ghostclient.fun.Fx;
import com.ghostclient.keybind.Keybind;
import com.ghostclient.module.Category;
import com.ghostclient.module.Module;
import com.ghostclient.setting.ModeSetting;
import com.ghostclient.setting.NumberSetting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.particle.ParticleEffect;
import net.minecraft.particle.ParticleTypes;

/** Spawns customizable particles that orbit around the local player. */
public final class AuraParticlesModule extends Module {
	private final ModeSetting mode = addSetting(
			new ModeSetting("mode", "Particles", "Glow", "Glow", "Flame", "Notes", "Hearts", "Stars"));
	private final NumberSetting radius = addSetting(
			new NumberSetting("radius", "Radius", 0.9, 0.3, 3.0, 0.1));
	private final NumberSetting count = addSetting(
			new NumberSetting("count", "Count", 2.0, 1.0, 10.0, 1.0));
	private final NumberSetting height = addSetting(
			new NumberSetting("height", "Height", 1.2, 0.3, 2.5, 0.1));

	private float angle;

	public AuraParticlesModule() {
		super("aura_particles", "AuraParticles", "Spawns customizable particles around you.",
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
	public void onTick(MinecraftClient client) {
		ClientPlayerEntity player = client.player;
		if (player == null || client.world == null) {
			return;
		}
		int particles = Math.max(1, (int) Math.round(count.getValue()));
		angle += 0.12F + particles * 0.01F;
		ParticleEffect effect = switch (mode.getValue()) {
			case "Flame" -> ParticleTypes.FLAME;
			case "Notes" -> ParticleTypes.NOTE;
			case "Hearts" -> ParticleTypes.HEART;
			case "Stars" -> ParticleTypes.END_ROD;
			default -> ParticleTypes.GLOW;
		};
		for (int i = 0; i < particles; i++) {
			double theta = angle + i * Math.PI * 2.0 / particles;
			double x = player.getX() + Math.cos(theta) * radius.getValue();
			double z = player.getZ() + Math.sin(theta) * radius.getValue();
			double y = player.getY() + height.getValue() * (0.55 + 0.35 * Math.sin(theta * 1.3 + angle));
			Fx.particle(client, effect, x, y, z, 0.0, 0.01, 0.0);
		}
	}
}
