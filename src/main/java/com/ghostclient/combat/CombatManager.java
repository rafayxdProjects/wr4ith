package com.ghostclient.combat;

import com.ghostclient.GhostClient;
import com.ghostclient.event.TickEvent;
import com.ghostclient.module.Module;
import com.ghostclient.module.ModuleManager;
import com.ghostclient.module.combat.CombatHelper;
import com.ghostclient.module.combat.CombatTargetingModule;
import com.ghostclient.module.fun.FakePlayerModule;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.decoration.ArmorStandEntity;
import net.minecraft.entity.player.PlayerEntity;

/**
 * Unified combat system: finds and scores combat targets, shares the current target
 * between modules, controls target switching and grants one action per tick so two
 * combat modules never send conflicting interactions in the same tick.
 */
public final class CombatManager {
	/** Conflict pairs: modules in one pair must never run at the same time. */
	private static final String[][] CONFLICTS = {
			{"triggerbot", "kill_aura"},
			{"auto_crystal", "auto_anchor"},
			{"auto_crystal", "bed_aura"},
			{"auto_anchor", "bed_aura"},
			{"surround", "self_trap"},
			{"surround", "burrow"},
			{"self_trap", "burrow"},
			{"anti_surround", "surround"},
			{"anti_surround", "self_trap"},
			{"anti_surround", "burrow"}
	};

	private record Candidate(LivingEntity entity, double distance, double health, int armor) {
	}

	private LivingEntity currentTarget;
	private long targetSinceNanos;
	private ClientWorld lastWorld;
	private String actionOwner;

	/** Called once per client tick before any module tick handler. */
	public void onTick(TickEvent event) {
		MinecraftClient client = event.client();
		actionOwner = null;
		ClientPlayerEntity player = client.player;
		ClientWorld world = client.world;
		if (world != lastWorld) {
			lastWorld = world;
			currentTarget = null;
			targetSinceNanos = 0L;
		}
		if (player == null || world == null || !player.isAlive() || player.isSpectator()) {
			currentTarget = null;
			return;
		}
		CombatTargetingModule targeting = targetingModule();
		if (targeting == null || !targeting.isEnabled()) {
			currentTarget = null;
			return;
		}

		double range = targeting.getTargetRange();
		boolean playersOnly = targeting.isPlayersOnly();
		List<Candidate> candidates = new ArrayList<>();
		for (Entity entity : world.getEntities()) {
			if (!(entity instanceof LivingEntity living) || living == player) {
				continue;
			}
			if (living instanceof ArmorStandEntity || !living.isAlive() || living.isRemoved() || living.isSpectator()
					|| FakePlayerModule.isFake(living)) {
				continue;
			}
			if (playersOnly && !(living instanceof PlayerEntity)) {
				continue;
			}
			double distance = living.squaredDistanceTo(player);
			if (distance > range * range) {
				continue;
			}
			candidates.add(new Candidate(living, Math.sqrt(distance),
					living.getHealth() + living.getAbsorptionAmount(), living.getArmor()));
		}
		if (candidates.isEmpty()) {
			currentTarget = null;
			return;
		}

		String priority = targeting.getPriority();
		Candidate best = null;
		Candidate current = null;
		for (Candidate candidate : candidates) {
			if (candidate.entity() == currentTarget) {
				current = candidate;
			}
			if (best == null || isBetter(candidate, best, priority)) {
				best = candidate;
			}
		}
		long now = System.nanoTime();
		if (current == null) {
			switchTarget(best.entity(), now);
			return;
		}
		if (best.entity() == current.entity()) {
			return;
		}
		long switchDelayNanos = (long) (targeting.getSwitchDelayMs() * 1_000_000.0);
		if (now - targetSinceNanos >= switchDelayNanos && isClearlyBetter(best, current, priority)) {
			switchTarget(best.entity(), now);
		}
	}

	private void switchTarget(LivingEntity target, long now) {
		currentTarget = target;
		targetSinceNanos = now;
	}

	private static boolean isBetter(Candidate a, Candidate b, String priority) {
		int compare = switch (priority) {
			case "Lowest Health" -> Double.compare(a.health(), b.health());
			case "Lowest Armor" -> Integer.compare(a.armor(), b.armor());
			default -> Double.compare(a.distance(), b.distance());
		};
		if (compare != 0) {
			return compare < 0;
		}
		return a.distance() < b.distance();
	}

	/** Keeps the current target until a new one is clearly better to avoid fast switching. */
	private static boolean isClearlyBetter(Candidate best, Candidate current, String priority) {
		return switch (priority) {
			case "Lowest Health" -> best.health() + 0.5 < current.health()
					&& best.distance() <= current.distance() + 4.0;
			case "Lowest Armor" -> best.armor() + 1 < current.armor()
					&& best.distance() <= current.distance() + 4.0;
			default -> best.distance() + 0.75 < current.distance();
		};
	}

	public LivingEntity getCurrentTarget() {
		return currentTarget;
	}

	/**
	 * Returns the shared target when it is valid for the calling module, or a local nearest
	 * target when shared targeting is off or the shared target is out of the module's range.
	 */
	public LivingEntity getTargetFor(Module module, ClientPlayerEntity player, ClientWorld world, double range,
			boolean playersOnly) {
		LivingEntity shared = currentTarget;
		if (shared != null && shared != player && shared.getEntityWorld() == world && shared.isAlive()
				&& !shared.isRemoved() && !shared.isSpectator()
				&& (!playersOnly || shared instanceof PlayerEntity)
				&& shared.squaredDistanceTo(player) <= range * range) {
			return shared;
		}
		return CombatHelper.findTarget(player, world, range, playersOnly);
	}

	/**
	 * Claims the single interaction slot of this tick. Returns false when another combat
	 * module already acted in this tick.
	 */
	public boolean tryClaimAction(String moduleId) {
		if (actionOwner == null || actionOwner.equals(moduleId)) {
			actionOwner = moduleId;
			return true;
		}
		return false;
	}

	public static boolean conflicts(String a, String b) {
		if (a == null || b == null || a.equals(b)) {
			return false;
		}
		for (String[] pair : CONFLICTS) {
			if ((pair[0].equals(a) && pair[1].equals(b)) || (pair[0].equals(b) && pair[1].equals(a))) {
				return true;
			}
		}
		return false;
	}

	/** Turns off enabled modules that conflict with the module being enabled. */
	public void disableConflicts(Module enabling) {
		GhostClient ghost = GhostClient.get();
		if (ghost == null || enabling == null) {
			return;
		}
		ModuleManager manager = ghost.getModuleManager();
		if (manager == null) {
			return;
		}
		for (Module other : manager.getModules()) {
			if (other == enabling || !other.isEnabled() || !conflicts(enabling.getId(), other.getId())) {
				continue;
			}
			try {
				other.setEnabled(false);
			} catch (RuntimeException ignored) {
				// The module stays in its previous state; the new module still takes over.
			}
		}
	}

	private static CombatTargetingModule targetingModule() {
		GhostClient ghost = GhostClient.get();
		if (ghost == null || ghost.getModuleManager() == null) {
			return null;
		}
		Module module = ghost.getModuleManager().getById("combat_targeting");
		return module instanceof CombatTargetingModule targeting ? targeting : null;
	}
}
