package com.ghostclient.module.fun;

import com.ghostclient.fun.Fx;
import com.ghostclient.keybind.Keybind;
import com.ghostclient.module.Category;
import com.ghostclient.module.Module;
import com.ghostclient.setting.BoolSetting;
import com.ghostclient.setting.NumberSetting;
import java.util.Random;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;

/** Launches client-side firework particle bursts above the player. */
public final class FireworkShowModule extends Module {
	private final NumberSetting interval = addSetting(
			new NumberSetting("interval", "Interval (s)", 2.0, 0.5, 10.0, 0.5));
	private final NumberSetting height = addSetting(
			new NumberSetting("height", "Height", 8.0, 2.0, 20.0, 1.0));
	private final NumberSetting spread = addSetting(
			new NumberSetting("spread", "Spread", 4.0, 0.0, 8.0, 0.5));
	private final BoolSetting sound = addSetting(
			new BoolSetting("sound", "Firework Sound", true));

	private final Random random = new Random();
	private long nextAtMs;

	public FireworkShowModule() {
		super("firework_show", "FireworkShow", "Launches client-side firework particle bursts above you.",
				Category.FUN, Keybind.NONE);
	}

	@Override
	protected void onEnabled() {
		nextAtMs = System.currentTimeMillis() + 300L;
	}

	@Override
	protected void onDisabled() {
		nextAtMs = 0L;
	}

	@Override
	public void onTick(MinecraftClient client) {
		ClientPlayerEntity player = client.player;
		if (player == null || client.world == null) {
			return;
		}
		long now = System.currentTimeMillis();
		if (now < nextAtMs) {
			return;
		}
		nextAtMs = now + (long) (interval.getValue() * 1000.0);
		double spreadValue = spread.getValue();
		for (int burst = 0; burst < 2; burst++) {
			double x = player.getX() + (random.nextDouble() - 0.5) * 2.0 * spreadValue;
			double z = player.getZ() + (random.nextDouble() - 0.5) * 2.0 * spreadValue;
			double y = player.getY() + height.getValue() + burst * 0.6 + random.nextDouble();
			int particles = 14;
			for (int i = 0; i < particles; i++) {
				double theta = i * Math.PI * 2.0 / particles + burst;
				double vx = Math.cos(theta) * 0.3;
				double vy = (random.nextDouble() - 0.25) * 0.3;
				double vz = Math.sin(theta) * 0.3;
				Fx.particle(client, ParticleTypes.FIREWORK, x, y, z, vx, vy, vz);
			}
			Fx.particle(client, ParticleTypes.END_ROD, x, y, z, 0.0, 0.02, 0.0);
		}
		if (sound.getValue()) {
			client.world.playSoundClient(player.getX(), player.getY() + height.getValue(), player.getZ(),
					SoundEvents.ENTITY_FIREWORK_ROCKET_TWINKLE, SoundCategory.PLAYERS, 0.7F, 1.0F, false);
		}
	}
}
