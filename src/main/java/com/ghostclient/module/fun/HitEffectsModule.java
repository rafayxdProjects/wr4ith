package com.ghostclient.module.fun;

import com.ghostclient.event.AttackEvent;
import com.ghostclient.fun.Fx;
import com.ghostclient.keybind.Keybind;
import com.ghostclient.module.Category;
import com.ghostclient.module.Module;
import com.ghostclient.setting.BoolSetting;
import com.ghostclient.setting.ModeSetting;
import com.ghostclient.setting.NumberSetting;
import java.util.Random;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.particle.ParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.util.math.Vec3d;

/** Spawns client-side particles at the target when the local player lands a hit. */
public final class HitEffectsModule extends Module {
	private final ModeSetting mode = addSetting(
			new ModeSetting("mode", "Effect", "Crit", "Crit", "Sweep", "Hearts", "Notes"));
	private final NumberSetting count = addSetting(
			new NumberSetting("count", "Particles", 6.0, 1.0, 20.0, 1.0));
	private final BoolSetting playersOnly = addSetting(
			new BoolSetting("players_only", "Players Only", false));

	private final Random random = new Random();

	public HitEffectsModule() {
		super("hit_effects", "HitEffects", "Spawns client-side particles when your hits land.",
				Category.FUN, Keybind.NONE);
	}

	@Override
	public void onAttack(AttackEvent event) {
		if (event == null || event.client() == null || event.attacker() == null
				|| event.attacker() != event.client().player || event.target() == event.attacker()) {
			return;
		}
		if (!(event.target() instanceof LivingEntity living) || !living.isAlive() || living.isRemoved()) {
			return;
		}
		if (playersOnly.getValue() && !(living instanceof PlayerEntity)) {
			return;
		}
		ParticleEffect effect = switch (mode.getValue()) {
			case "Sweep" -> ParticleTypes.SWEEP_ATTACK;
			case "Hearts" -> ParticleTypes.HEART;
			case "Notes" -> ParticleTypes.NOTE;
			default -> ParticleTypes.CRIT;
		};
		Vec3d center = living.getBoundingBox().getCenter();
		int particles = Math.max(1, (int) Math.round(count.getValue()));
		for (int i = 0; i < particles; i++) {
			double ox = (random.nextDouble() - 0.5) * 0.5;
			double oy = (random.nextDouble() - 0.5) * 0.5;
			double oz = (random.nextDouble() - 0.5) * 0.5;
			double speed = 0.1 + random.nextDouble() * 0.12;
			double theta = random.nextDouble() * Math.PI * 2.0;
			Fx.particle(event.client(), effect, center.x + ox, center.y + oy, center.z + oz,
					Math.cos(theta) * speed, 0.05 + random.nextDouble() * 0.08, Math.sin(theta) * speed);
		}
	}
}
