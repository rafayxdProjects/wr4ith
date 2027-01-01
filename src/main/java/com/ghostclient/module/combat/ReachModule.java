package com.ghostclient.module.combat;

import com.ghostclient.keybind.Keybind;
import com.ghostclient.module.Category;
import com.ghostclient.module.CompatStatus;
import com.ghostclient.module.Module;
import com.ghostclient.setting.NumberSetting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.attribute.EntityAttributeInstance;
import net.minecraft.entity.attribute.EntityAttributes;

/**
 * Raises the local entity interaction range by the chosen extra distance. The value is
 * used by target search and by the attack range check. A server with its own reach check
 * can still reject attacks beyond vanilla range. The original value is restored when
 * the module is turned off.
 */
public final class ReachModule extends Module {
	private final NumberSetting extra = addSetting(
			new NumberSetting("extra", "Extra Reach", 1.0, 0.25, 3.0, 0.25));

	private ClientPlayerEntity trackedPlayer;
	private double previousValue;
	private boolean changed;

	public ReachModule() {
		super("reach", "Reach", "Attack targets a little farther away. Servers may reject this.",
				Category.COMBAT, Keybind.NONE, CompatStatus.UNTESTED);
	}

	@Override
	protected void onEnabled() {
		trackedPlayer = null;
		changed = false;
	}

	@Override
	protected void onDisabled() {
		restore();
	}

	@Override
	public void onWorldChange(ClientWorld world) {
		restore();
	}

	@Override
	public void onTick(MinecraftClient client) {
		ClientPlayerEntity player = client.player;
		if (player == null || client.world == null) {
			return;
		}
		if (trackedPlayer != player) {
			restore();
			trackedPlayer = player;
			EntityAttributeInstance attribute = player.getAttributeInstance(EntityAttributes.ENTITY_INTERACTION_RANGE);
			if (attribute == null) {
				return;
			}
			previousValue = attribute.getBaseValue();
			changed = true;
		}
		EntityAttributeInstance attribute = player.getAttributeInstance(EntityAttributes.ENTITY_INTERACTION_RANGE);
		if (attribute == null) {
			return;
		}
		double target = previousValue + extra.getValue();
		if (Math.abs(attribute.getBaseValue() - target) > 0.0001) {
			attribute.setBaseValue(target);
		}
	}

	private void restore() {
		if (changed && trackedPlayer != null) {
			EntityAttributeInstance attribute = trackedPlayer.getAttributeInstance(EntityAttributes.ENTITY_INTERACTION_RANGE);
			if (attribute != null) {
				attribute.setBaseValue(previousValue);
			}
		}
		trackedPlayer = null;
		changed = false;
	}
}
