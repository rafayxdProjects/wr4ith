package com.ghostclient.module.combat;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;

/**
 * Remembers recently attacked entities for a short time and reports which of them died.
 * References are dropped after a few seconds or on world change, so nothing leaks.
 */
final class KillTracker {
	private static final long TTL_NANOS = 3_000_000_000L;

	private record Tracked(Entity entity, long expiresNanos) {
	}

	private final Map<Integer, Tracked> tracked = new HashMap<>();

	void record(Entity entity) {
		if (entity == null) {
			return;
		}
		if (entity instanceof LivingEntity living && living.isDead()) {
			return;
		}
		tracked.put(entity.getId(), new Tracked(entity, System.nanoTime() + TTL_NANOS));
	}

	/** Returns entities that died since the last poll and removes expired entries. */
	List<Entity> poll(ClientWorld world) {
		if (tracked.isEmpty()) {
			return Collections.emptyList();
		}
		long now = System.nanoTime();
		List<Entity> killed = null;
		Iterator<Map.Entry<Integer, Tracked>> iterator = tracked.entrySet().iterator();
		while (iterator.hasNext()) {
			Tracked entry = iterator.next().getValue();
			Entity entity = entry.entity();
			boolean gone = world == null || entity == null || entity.getEntityWorld() != world
					|| entity.isRemoved()
					|| (entity instanceof LivingEntity living && living.isDead());
			if (gone) {
				if (entity instanceof LivingEntity living && living.isDead()) {
					if (killed == null) {
						killed = new ArrayList<>();
					}
					killed.add(living);
				}
				iterator.remove();
			} else if (now > entry.expiresNanos()) {
				iterator.remove();
			}
		}
		return killed == null ? Collections.emptyList() : killed;
	}

	void clear() {
		tracked.clear();
	}
}
