package com.ghostclient.module.fun;

import com.ghostclient.fun.Fx;
import com.ghostclient.keybind.Keybind;
import com.ghostclient.module.Category;
import com.ghostclient.module.Module;
import com.ghostclient.setting.ModeSetting;
import com.ghostclient.setting.NumberSetting;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.decoration.ArmorStandEntity;
import net.minecraft.particle.ParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;

/** Spawns a client-side particle effect when the player or a nearby mob dies. */
public final class DeathEffectModule extends Module {
	private static final long TTL_NANOS = 3_000_000_000L;
	private static final int MAX_TRACKED = 64;

	private record Tracked(Entity entity, long expiresNanos) {
	}

	private final ModeSetting mode = addSetting(
			new ModeSetting("mode", "Effect", "Burst", "Burst", "Smoke", "Souls"));
	private final NumberSetting radius = addSetting(
			new NumberSetting("radius", "Radius", 8.0, 4.0, 16.0, 1.0));

	private final Map<Integer, Tracked> tracked = new HashMap<>();
	private boolean playerDead;

	public DeathEffectModule() {
		super("death_effect", "DeathEffect", "Spawns a client-side particle effect when you or a nearby mob dies.",
				Category.FUN, Keybind.NONE);
	}

	@Override
	protected void onEnabled() {
		clear();
	}

	@Override
	protected void onDisabled() {
		clear();
	}

	@Override
	public void onWorldChange(ClientWorld world) {
		clear();
	}

	private void clear() {
		tracked.clear();
		playerDead = false;
	}

	@Override
	public void onTick(MinecraftClient client) {
		ClientPlayerEntity player = client.player;
		if (player == null || client.world == null) {
			return;
		}
		boolean dead = player.isDead() || player.getHealth() <= 0.0F;
		if (dead && !playerDead) {
			burst(client, player.getX(), player.getY() + 1.0, player.getZ());
		}
		playerDead = dead;

		long now = System.nanoTime();
		Iterator<Map.Entry<Integer, Tracked>> iterator = tracked.entrySet().iterator();
		while (iterator.hasNext()) {
			Tracked entry = iterator.next().getValue();
			Entity entity = entry.entity();
			boolean gone = entity == null || entity.isRemoved() || entity.getEntityWorld() != client.world;
			boolean died = entity instanceof LivingEntity living && living.isDead();
			if (died) {
				burst(client, entity.getX(), entity.getBoundingBox().getCenter().y, entity.getZ());
				iterator.remove();
			} else if (gone || now > entry.expiresNanos()) {
				iterator.remove();
			}
		}

		Box box = player.getBoundingBox().expand(radius.getValue());
		List<LivingEntity> entities = client.world.getEntitiesByClass(LivingEntity.class, box,
				entity -> entity != player && !(entity instanceof ArmorStandEntity) && entity.isAlive()
						&& !entity.isRemoved());
		for (LivingEntity entity : entities) {
			if (tracked.size() >= MAX_TRACKED) {
				break;
			}
			tracked.put(entity.getId(), new Tracked(entity, now + TTL_NANOS));
		}
	}

	private void burst(MinecraftClient client, double x, double y, double z) {
		String selected = mode.getValue();
		ParticleEffect primary = switch (selected) {
			case "Smoke" -> ParticleTypes.WHITE_SMOKE;
			case "Souls" -> ParticleTypes.SOUL;
			default -> ParticleTypes.FIREWORK;
		};
		ParticleEffect secondary = switch (selected) {
			case "Smoke" -> ParticleTypes.CLOUD;
			case "Souls" -> ParticleTypes.SCULK_SOUL;
			default -> ParticleTypes.CRIT;
		};
		for (int i = 0; i < 14; i++) {
			double theta = i * Math.PI * 2.0 / 14.0;
			double speed = 0.18 + (i % 3) * 0.06;
			double vx = Math.cos(theta) * speed;
			double vz = Math.sin(theta) * speed;
			double vy = 0.08 + (i % 4) * 0.04;
			Fx.particle(client, primary, x, y, z, vx, vy, vz);
			if (i % 2 == 0) {
				Fx.particle(client, secondary, x, y + 0.4, z, vx * 0.6, vy * 0.6, vz * 0.6);
			}
		}
	}
}
