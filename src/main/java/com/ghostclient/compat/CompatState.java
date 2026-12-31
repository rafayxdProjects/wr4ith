package com.ghostclient.compat;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Consumer;

/**
 * Pure compatibility state: profile limits, per-profile counters, recent actions and the
 * bounded diagnostic event list. This class has no Minecraft imports so the profile rules
 * can be tested without a game client.
 */
public final class CompatState {
	public record Decision(boolean allowed, String reason) {
		private static final Decision ALLOW = new Decision(true, null);
	}

	public record Stats(long actions, long blocked, long unconfirmed, long corrections) {
	}

	public record Event(long timeMillis, AcProfile profile, String moduleId, String type, String detail) {
	}

	private static final int MAX_EVENTS = 250;
	private static final long BASE_INVENTORY_INTERVAL_MS = 60L;
	private static final long BLOCKED_EVENT_INTERVAL_NANOS = 1_000_000_000L;
	private static final long RECENT_ACTION_WINDOW_NANOS = 1_500_000_000L;
	private static final int ACTIONS = 0;
	private static final int BLOCKED = 1;
	private static final int UNCONFIRMED = 2;
	private static final int CORRECTIONS = 3;

	private final EnumMap<AcProfile, long[]> counters = new EnumMap<>(AcProfile.class);
	private final ArrayDeque<Event> events = new ArrayDeque<>();
	private final Map<String, Long> lastModuleActionNanos = new HashMap<>();
	private final Map<String, Integer> consecutiveUnconfirmed = new HashMap<>();
	private final Map<String, Long> blockedEventNanos = new HashMap<>();
	private final Map<String, Long> diagnosticEventNanos = new HashMap<>();
	private AcProfile profile;
	private long lastActionNanos;
	private long lastInventoryNanos;
	private Consumer<Event> listener;

	public CompatState(AcProfile initialProfile) {
		this.profile = initialProfile == null ? AcProfile.OFF : initialProfile;
		for (AcProfile value : AcProfile.values()) {
			counters.put(value, new long[4]);
		}
	}

	public void setListener(Consumer<Event> listener) {
		this.listener = listener;
	}

	public synchronized AcProfile currentProfile() {
		return profile;
	}

	public synchronized void setProfile(AcProfile newProfile) {
		AcProfile target = newProfile == null ? AcProfile.OFF : newProfile;
		if (target == profile) {
			return;
		}
		profile = target;
		lastActionNanos = 0L;
		lastInventoryNanos = 0L;
		blockedEventNanos.clear();
		addEvent(target, "monitor", "profile", "profile set to " + target.getDisplayName());
	}

	/**
	 * Checks the active profile for one automated action and records it when it is allowed.
	 * A null module id means a normal player action; those are always allowed and are not
	 * counted, because the compatibility monitor must not change manual play.
	 */
	public synchronized Decision beginAction(String moduleId, ActionType type, double reach, long nowNanos) {
		if (moduleId == null || moduleId.isEmpty()) {
			return Decision.ALLOW;
		}
		AcProfile active = profile;
		String reason = null;
		if (type == ActionType.MOVEMENT_PACKET && !active.allowsMovementPackets()) {
			reason = "movement packets are disabled in the " + active.getDisplayName() + " test profile";
		} else if (active != AcProfile.OFF && type != ActionType.INVENTORY && type != ActionType.MOVEMENT_PACKET
				&& reach > active.getMaxReach() + 0.0001) {
			reason = String.format(Locale.ROOT, "reach %.2f is above the profile limit %.2f", reach,
					active.getMaxReach());
		} else {
			long gapNanos = profileGapNanos(active, type);
			long lastNanos = type == ActionType.INVENTORY ? lastInventoryNanos : lastActionNanos;
			if (gapNanos > 0L && lastNanos != 0L && nowNanos - lastNanos < gapNanos) {
				reason = String.format(Locale.ROOT, "delay is below the %s profile minimum of %d ms",
						active.getDisplayName(), Math.round(gapNanos / 1_000_000.0));
			}
		}

		if (reason != null) {
			String key = moduleId + "|" + type.name();
			long lastEvent = blockedEventNanos.getOrDefault(key, 0L);
			if (lastEvent == 0L || nowNanos - lastEvent >= BLOCKED_EVENT_INTERVAL_NANOS) {
				blockedEventNanos.put(key, nowNanos);
				countersFor(active)[BLOCKED]++;
				addEvent(active, moduleId, "blocked", type.getDisplayName() + ": " + reason);
			}
			return new Decision(false, reason);
		}

		countersFor(active)[ACTIONS]++;
		lastModuleActionNanos.put(moduleId, nowNanos);
		if (type == ActionType.INVENTORY) {
			lastInventoryNanos = nowNanos;
		} else if (type != ActionType.MOVEMENT_PACKET) {
			lastActionNanos = nowNanos;
		}
		return Decision.ALLOW;
	}

	/** Records a confirmed action; used to reset the consecutive unconfirmed count. */
	public synchronized void noteConfirmed(String moduleId) {
		if (moduleId != null) {
			consecutiveUnconfirmed.remove(moduleId);
		}
	}

	/** Records a server correction or rejected action that is not tied to one module. */
	public synchronized void noteServerCorrection(String moduleId, String detail) {
		AcProfile active = profile;
		countersFor(active)[CORRECTIONS]++;
		addEvent(active, moduleId == null ? "server" : moduleId, "correction", detail);
	}

	/**
	 * Records a combat interaction failure (for example a target outside entity reach).
	 * Repeated failures of the same module are logged at most once per second.
	 */
	public synchronized void noteCombatFailure(String moduleId, String detail, long nowNanos) {
		noteDiagnostic(profile, moduleId == null ? "combat" : moduleId, "combat", detail, nowNanos);
	}

	/** Records a network or connection handling error, at most once per second. */
	public synchronized void noteNetworkError(String detail, long nowNanos) {
		noteDiagnostic(profile, "network", "network", detail, nowNanos);
	}

	/** Clears unconfirmed counters after a world change or reconnect. */
	public synchronized void clearAllUnconfirmed() {
		consecutiveUnconfirmed.clear();
		blockedEventNanos.clear();
		diagnosticEventNanos.clear();
	}

	private void noteDiagnostic(AcProfile active, String moduleId, String type, String detail, long nowNanos) {
		String key = type + "|" + moduleId;
		long last = diagnosticEventNanos.getOrDefault(key, 0L);
		if (last != 0L && nowNanos - last < BLOCKED_EVENT_INTERVAL_NANOS) {
			return;
		}
		diagnosticEventNanos.put(key, nowNanos);
		addEvent(active, moduleId, type, detail);
	}

	/** Returns the module id of the most recent automated action inside the time window, or null. */
	public synchronized String moduleForRecentAction(long nowNanos) {
		String found = null;
		long newest = 0L;
		for (Map.Entry<String, Long> entry : lastModuleActionNanos.entrySet()) {
			long when = entry.getValue();
			if (when > nowNanos) {
				continue;
			}
			if (nowNanos - when <= RECENT_ACTION_WINDOW_NANOS && when >= newest) {
				newest = when;
				found = entry.getKey();
			}
		}
		return found;
	}

	/** Returns how many unconfirmed actions this module has in a row. */
	public synchronized int unconfirmedCount(String moduleId) {
		return moduleId == null ? 0 : consecutiveUnconfirmed.getOrDefault(moduleId, 0);
	}

	/** True when the active profile wants this module turned off after its unconfirmed actions. */
	public synchronized boolean shouldFailSafe(String moduleId) {
		return profile.shouldFailSafe(unconfirmedCount(moduleId));
	}

	/** Records an unconfirmed action and returns the new consecutive count for the module. */
	public synchronized int noteUnconfirmed(String moduleId, String detail) {
		AcProfile active = profile;
		countersFor(active)[UNCONFIRMED]++;
		int count = 1 + (moduleId == null ? 0 : consecutiveUnconfirmed.getOrDefault(moduleId, 0));
		if (moduleId != null) {
			consecutiveUnconfirmed.put(moduleId, count);
		}
		addEvent(active, moduleId == null ? "unknown" : moduleId, "unconfirmed", detail);
		return count;
	}

	public synchronized void noteFailSafe(String moduleId, String detail) {
		consecutiveUnconfirmed.remove(moduleId);
		addEvent(profile, moduleId == null ? "unknown" : moduleId, "failsafe", detail);
	}

	public synchronized void clearUnconfirmed(String moduleId) {
		if (moduleId != null) {
			consecutiveUnconfirmed.remove(moduleId);
		}
	}

	public synchronized void resetInventoryTimer() {
		lastInventoryNanos = 0L;
	}

	public synchronized Stats stats(AcProfile target) {
		long[] values = countersFor(target == null ? AcProfile.OFF : target);
		return new Stats(values[ACTIONS], values[BLOCKED], values[UNCONFIRMED], values[CORRECTIONS]);
	}

	public synchronized List<Event> events() {
		return List.copyOf(new ArrayList<>(events));
	}

	private long[] countersFor(AcProfile target) {
		return counters.computeIfAbsent(target, key -> new long[4]);
	}

	private static long profileGapNanos(AcProfile active, ActionType type) {
		if (type == ActionType.INVENTORY) {
			long gapMs = Math.max(BASE_INVENTORY_INTERVAL_MS, active.getMinInventoryIntervalMs());
			return gapMs * 1_000_000L;
		}
		if (type == ActionType.MOVEMENT_PACKET) {
			return 0L;
		}
		return active.getMinActionIntervalMs() * 1_000_000L;
	}

	private void addEvent(AcProfile active, String moduleId, String type, String detail) {
		Event event = new Event(System.currentTimeMillis(), active, moduleId, type, detail);
		events.addLast(event);
		while (events.size() > MAX_EVENTS) {
			events.removeFirst();
		}
		if (listener != null) {
			try {
				listener.accept(event);
			} catch (RuntimeException ignored) {
				// A diagnostic sink must never break the action path.
			}
		}
	}
}
