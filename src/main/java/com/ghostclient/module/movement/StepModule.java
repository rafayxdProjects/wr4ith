package com.ghostclient.module.movement;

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
 * Raises the local step height attribute so the player can walk up taller blocks.
 * The original value is restored when the module is turned off.
 */
public final class StepModule extends Module {
	private final NumberSetting height = addSetting(
			new NumberSetting("height", "Step Height", 1.25, 1.0, 2.5, 0.25));

	private ClientPlayerEntity trackedPlayer;
	private double previousValue;
	private boolean changed;

	public StepModule() {
		super("step", "Step", "Lets you walk up taller blocks by raising your step height.",
				Category.MOVEMENT, Keybind.NONE, CompatStatus.UNTESTED);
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
			EntityAttributeInstance attribute = player.getAttributeInstance(EntityAttributes.STEP_HEIGHT);
			if (attribute != null) {
				previousValue = attribute.getBaseValue();
			}
		}
		EntityAttributeInstance attribute = player.getAttributeInstance(EntityAttributes.STEP_HEIGHT);
		if (attribute == null) {
			return;
		}
		double target = height.getValue();
		if (Math.abs(attribute.getBaseValue() - target) > 0.0001) {
			attribute.setBaseValue(target);
			changed = true;
		}
	}

	private void restore() {
		if (changed && trackedPlayer != null) {
			EntityAttributeInstance attribute = trackedPlayer.getAttributeInstance(EntityAttributes.STEP_HEIGHT);
			if (attribute != null) {
				attribute.setBaseValue(previousValue);
			}
		}
		trackedPlayer = null;
		changed = false;
	}
}
