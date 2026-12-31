package com.ghostclient.module.fun;

import com.ghostclient.fun.Fx;
import com.ghostclient.keybind.Keybind;
import com.ghostclient.module.Category;
import com.ghostclient.module.Module;
import com.ghostclient.setting.ModeSetting;
import com.ghostclient.setting.NumberSetting;
import java.util.Random;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.particle.ParticleEffect;
import net.minecraft.particle.ParticleTypes;

/** Spawns colorful celebration particles around the player. */
public final class ConfettiModule extends Module {
	private static final int COLOR_COUNT = 6;

	private final ModeSetting pattern = addSetting(
			new ModeSetting("pattern", "Pattern", "Rain", "Rain", "Burst", "Fountain"));
	private final NumberSetting rate = addSetting(
			new NumberSetting("rate", "Rate (ticks)", 2.0, 1.0, 20.0, 1.0));
	private final NumberSetting spread = addSetting(
			new NumberSetting("spread", "Spread", 3.0, 1.0, 8.0, 0.5));
	private final NumberSetting height = addSetting(
			new NumberSetting("height", "Height", 2.0, 1.0, 6.0, 0.5));

	private final Random random = new Random();
	private int ticks;
	private int colorIndex;

	public ConfettiModule() {
		super("confetti", "Confetti", "Spawns colorful celebration particles around you.",
				Category.FUN, Keybind.NONE);
	}

	@Override
	protected void onEnabled() {
		ticks = 0;
		colorIndex = 0;
	}

	@Override
	protected void onDisabled() {
		ticks = 0;
		colorIndex = 0;
	}

	@Override
	public void onTick(MinecraftClient client) {
		ClientPlayerEntity player = client.player;
		if (player == null || client.world == null) {
			return;
		}
		int rateTicks = Math.max(1, (int) Math.round(rate.getValue()));
		ticks++;
		if (ticks < rateTicks) {
			return;
		}
		ticks = 0;
		String selected = pattern.getValue();
		double spreadValue = spread.getValue();
		double heightValue = height.getValue();
		for (int i = 0; i < 3; i++) {
			ParticleEffect effect = color(colorIndex++ % COLOR_COUNT);
			double angle = random.nextDouble() * Math.PI * 2.0;
			double x = player.getX() + (random.nextDouble() - 0.5) * 2.0 * spreadValue;
			double z = player.getZ() + (random.nextDouble() - 0.5) * 2.0 * spreadValue;
			if ("Burst".equals(selected)) {
				double y = player.getY() + heightValue;
				double speed = 0.25 + random.nextDouble() * 0.2;
				Fx.particle(client, effect, x, y, z, Math.cos(angle) * speed, 0.1 + random.nextDouble() * 0.15,
						Math.sin(angle) * speed);
			} else if ("Fountain".equals(selected)) {
				Fx.particle(client, effect, player.getX(), player.getY() + 0.2, player.getZ(),
						Math.cos(angle) * 0.15, 0.22 + random.nextDouble() * 0.12, Math.sin(angle) * 0.15);
			} else {
				double y = player.getY() + heightValue + random.nextDouble() * 1.5;
				Fx.particle(client, effect, x, y, z, 0.0, -0.04, 0.0);
			}
		}
	}

	private static ParticleEffect color(int index) {
		return switch (index) {
			case 0 -> ParticleTypes.FIREWORK;
			case 1 -> ParticleTypes.HEART;
			case 2 -> ParticleTypes.HAPPY_VILLAGER;
			case 3 -> ParticleTypes.SNOWFLAKE;
			case 4 -> ParticleTypes.GLOW;
			default -> ParticleTypes.NOTE;
		};
	}
}
