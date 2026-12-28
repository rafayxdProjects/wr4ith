package com.ghostclient.module.combat;

import com.ghostclient.event.AttackEvent;
import com.ghostclient.keybind.Keybind;
import com.ghostclient.module.Category;
import com.ghostclient.module.Module;
import com.ghostclient.notify.Notifier;
import com.ghostclient.setting.BoolSetting;
import com.ghostclient.setting.NumberSetting;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;

/**
 * Sends configurable chat notifications for combat events: hits, kills and low health.
 */
public final class CombatNotificationsModule extends Module {
	private static final long HIT_NOTIFY_COOLDOWN_NANOS = 400_000_000L;

	private final BoolSetting onHit = addSetting(
			new BoolSetting("on_hit", "Notify On Hit", true));
	private final BoolSetting onKill = addSetting(
			new BoolSetting("on_kill", "Notify On Kill", true));
	private final BoolSetting onLowHealth = addSetting(
			new BoolSetting("on_low_health", "Notify On Low Health", false));
	private final NumberSetting lowThreshold = addSetting(
			new NumberSetting("low_threshold", "Low Health Threshold", 6.0, 1.0, 19.0, 1.0));

	private final KillTracker killTracker = new KillTracker();
	private long lastHitNotifyNanos;
	private boolean lowHealthNotified;

	public CombatNotificationsModule() {
		super("combat_notifications", "Combat Notifications", "Chat alerts for hits, kills and low health.", Category.COMBAT, Keybind.NONE);
	}

	@Override
	protected void onEnabled() {
		killTracker.clear();
		lastHitNotifyNanos = 0L;
		lowHealthNotified = false;
	}

	@Override
	protected void onDisabled() {
		killTracker.clear();
		lowHealthNotified = false;
	}

	@Override
	public void onWorldChange(ClientWorld world) {
		killTracker.clear();
		lowHealthNotified = false;
	}

	@Override
	public void onAttack(AttackEvent event) {
		if (!(event.target() instanceof LivingEntity living) || living == event.attacker()) {
			return;
		}
		if (!living.isAlive() || living.isRemoved()) {
			return;
		}
		killTracker.record(living);
		if (onHit.getValue()) {
			long now = System.nanoTime();
			if (lastHitNotifyNanos == 0L || now - lastHitNotifyNanos >= HIT_NOTIFY_COOLDOWN_NANOS) {
				Notifier.info("Hit " + living.getName().getString(), Notifier.MODULE_NAME_COLOR);
				lastHitNotifyNanos = now;
			}
		}
	}

	@Override
	public void onTick(MinecraftClient client) {
		ClientPlayerEntity player = client.player;
		if (player == null || client.world == null) {
			return;
		}
		// Always poll so expired tracked entities are released even while kill alerts are off.
		List<Entity> killed = killTracker.poll(client.world);
		if (onKill.getValue() && !killed.isEmpty()) {
			boolean victimsArePlayers = killed.stream().allMatch(entity -> entity instanceof PlayerEntity);
			if (victimsArePlayers) {
				for (Entity victim : killed) {
					Notifier.info("Killed " + victim.getName().getString(), Notifier.ON_COLOR);
				}
			} else {
				Notifier.info("Killed " + killed.get(killed.size() - 1).getName().getString(), Notifier.ON_COLOR);
			}
		}
		if (onLowHealth.getValue()) {
			float health = player.getHealth();
			float threshold = lowThreshold.getValue().floatValue();
			if (health > 0.0F && health <= threshold) {
				if (!lowHealthNotified) {
					Notifier.info("Low health: " + String.format(Locale.ROOT, "%.1f", health) + " HP", Notifier.OFF_COLOR);
					lowHealthNotified = true;
				}
			} else if (health > threshold) {
				lowHealthNotified = false;
			}
		}
	}
}
