package com.ghostclient.module.fun;

import com.ghostclient.event.AttackEvent;
import com.ghostclient.fun.Fx;
import com.ghostclient.keybind.Keybind;
import com.ghostclient.module.Category;
import com.ghostclient.module.Module;
import com.ghostclient.setting.BoolSetting;
import com.ghostclient.setting.ModeSetting;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.particle.ParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;

/** Spawns a client-side celebration when an entity you attacked dies. */
public final class KillEffectsModule extends Module {
	private static final long TTL_NANOS = 3_000_000_000L;

	private record Tracked(Entity entity, long expiresNanos) {
	}

	private final ModeSetting mode = addSetting(
			new ModeSetting("mode", "Effect", "Firework", "Firework", "Totem", "Burst"));
	private final BoolSetting sound = addSetting(
			new BoolSetting("sound", "Sound", true));

	private final Map<Integer, Tracked> tracked = new HashMap<>();

	public KillEffectsModule() {
		super("kill_effects", "KillEffects", "Spawns a client-side celebration after your kills.",
				Category.FUN, Keybind.NONE);
	}

	@Override
	protected void onEnabled() {
		tracked.clear();
	}

	@Override
	protected void onDisabled() {
		tracked.clear();
	}

	@Override
	public void onWorldChange(ClientWorld world) {
		tracked.clear();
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
		tracked.put(living.getId(), new Tracked(living, System.nanoTime() + TTL_NANOS));
	}

	@Override
	public void onTick(MinecraftClient client) {
		if (tracked.isEmpty() || client.world == null) {
			return;
		}
		long now = System.nanoTime();
		Iterator<Map.Entry<Integer, Tracked>> iterator = tracked.entrySet().iterator();
		while (iterator.hasNext()) {
			Tracked entry = iterator.next().getValue();
			Entity entity = entry.entity();
			if (entity == null || entity.getEntityWorld() != client.world || entity.isRemoved()) {
				if (entity instanceof LivingEntity living && living.isDead()) {
					celebrate(client, living);
				}
				iterator.remove();
			} else if (entity instanceof LivingEntity living && living.isDead()) {
				celebrate(client, living);
				iterator.remove();
			} else if (now > entry.expiresNanos()) {
				iterator.remove();
			}
		}
	}

	private void celebrate(MinecraftClient client, LivingEntity entity) {
		double x = entity.getX();
		double y = entity.getBoundingBox().getCenter().y;
		double z = entity.getZ();
		ParticleEffect primary = switch (mode.getValue()) {
			case "Totem" -> ParticleTypes.TOTEM_OF_UNDYING;
			case "Burst" -> ParticleTypes.FLAME;
			default -> ParticleTypes.FIREWORK;
		};
		for (int i = 0; i < 18; i++) {
			double theta = i * Math.PI * 2.0 / 18.0;
			double speed = 0.22 + (i % 3) * 0.06;
			Fx.particle(client, primary, x, y, z, Math.cos(theta) * speed, 0.14, Math.sin(theta) * speed);
			if (i % 3 == 0) {
				Fx.particle(client, ParticleTypes.END_ROD, x, y + 0.3, z, Math.cos(theta) * 0.1, 0.2,
						Math.sin(theta) * 0.1);
			}
		}
		if (sound.getValue()) {
			client.world.playSoundClient(x, y, z, SoundEvents.ENTITY_FIREWORK_ROCKET_TWINKLE,
					SoundCategory.PLAYERS, 0.8F, 1.0F, false);
		}
	}
}
