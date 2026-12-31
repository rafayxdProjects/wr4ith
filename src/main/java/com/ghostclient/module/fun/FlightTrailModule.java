package com.ghostclient.module.fun;

import com.ghostclient.fun.Fx;
import com.ghostclient.keybind.Keybind;
import com.ghostclient.module.Category;
import com.ghostclient.module.Module;
import com.ghostclient.setting.BoolSetting;
import com.ghostclient.setting.ModeSetting;
import com.ghostclient.setting.NumberSetting;
import java.util.Random;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.particle.ParticleEffect;
import net.minecraft.particle.ParticleTypes;

/** Leaves a custom client-side particle trail behind the player while airborne. */
public final class FlightTrailModule extends Module {
	private final ModeSetting mode = addSetting(
			new ModeSetting("mode", "Trail", "Flame", "Flame", "Cloud", "Stars", "Sparks"));
	private final BoolSetting onlyElytra = addSetting(
			new BoolSetting("only_elytra", "Only While Gliding", false));
	private final NumberSetting interval = addSetting(
			new NumberSetting("interval", "Interval (ticks)", 1.0, 1.0, 5.0, 1.0));

	private final Random random = new Random();
	private int ticks;

	public FlightTrailModule() {
		super("flight_trail", "FlightTrail", "Leaves a customizable particle trail while you are airborne.",
				Category.FUN, Keybind.NONE);
	}

	@Override
	protected void onEnabled() {
		ticks = 0;
	}

	@Override
	protected void onDisabled() {
		ticks = 0;
	}

	@Override
	public void onTick(MinecraftClient client) {
		ClientPlayerEntity player = client.player;
		if (player == null || client.world == null || !player.isAlive()) {
			return;
		}
		if (onlyElytra.getValue() && !player.isGliding()) {
			return;
		}
		if (player.isOnGround() && !player.isGliding()) {
			return;
		}
		int rate = Math.max(1, (int) Math.round(interval.getValue()));
		ticks++;
		if (ticks < rate) {
			return;
		}
		ticks = 0;
		ParticleEffect effect = switch (mode.getValue()) {
			case "Cloud" -> ParticleTypes.CLOUD;
			case "Stars" -> ParticleTypes.END_ROD;
			case "Sparks" -> ParticleTypes.CRIT;
			default -> ParticleTypes.FLAME;
		};
		double x = player.getX() - player.getVelocity().x + (random.nextDouble() - 0.5) * 0.3;
		double y = player.getY() + 0.1 + random.nextDouble() * 0.2;
		double z = player.getZ() - player.getVelocity().z + (random.nextDouble() - 0.5) * 0.3;
		Fx.particle(client, effect, x, y, z, 0.0, -0.01, 0.0);
	}
}
