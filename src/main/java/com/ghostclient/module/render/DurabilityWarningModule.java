package com.ghostclient.module.render;

import com.ghostclient.keybind.Keybind;
import com.ghostclient.module.Category;
import com.ghostclient.module.Module;
import com.ghostclient.notify.Notifier;
import com.ghostclient.setting.BoolSetting;
import com.ghostclient.setting.NumberSetting;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.ItemStack;

/** Sends one chat warning when a piece of equipment drops below the set durability. */
public final class DurabilityWarningModule extends Module {
	private static final EquipmentSlot[] ARMOR = {
			EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET
	};

	private final NumberSetting threshold = addSetting(
			new NumberSetting("threshold", "Threshold (%)", 15.0, 5.0, 50.0, 1.0));
	private final NumberSetting interval = addSetting(
			new NumberSetting("interval", "Check Interval (s)", 5.0, 1.0, 30.0, 1.0));
	private final BoolSetting includeTools = addSetting(
			new BoolSetting("include_tools", "Include Held Items", true));

	private final Set<String> warned = new HashSet<>();
	private int ticks;

	public DurabilityWarningModule() {
		super("durability_warning", "DurabilityWarning", "Warns you when your equipment durability is low.",
				Category.RENDER, Keybind.NONE);
	}

	@Override
	protected void onEnabled() {
		warned.clear();
		ticks = 0;
	}

	@Override
	protected void onDisabled() {
		warned.clear();
		ticks = 0;
	}

	@Override
	public void onWorldChange(ClientWorld world) {
		warned.clear();
		ticks = 0;
	}

	@Override
	public void onTick(MinecraftClient client) {
		ClientPlayerEntity player = client.player;
		if (player == null || client.world == null) {
			return;
		}
		int intervalTicks = Math.max(1, (int) Math.round(interval.getValue() * 20.0));
		ticks++;
		if (ticks < intervalTicks) {
			return;
		}
		ticks = 0;
		for (EquipmentSlot slot : ARMOR) {
			check(slot.name(), player.getEquippedStack(slot));
		}
		if (includeTools.getValue()) {
			check("main_hand", player.getMainHandStack());
			check("off_hand", player.getOffHandStack());
		}
	}

	private void check(String key, ItemStack stack) {
		boolean low = false;
		int percent = 0;
		if (!stack.isEmpty() && stack.isDamageable() && stack.getMaxDamage() > 0) {
			int remaining = Math.max(0, stack.getMaxDamage() - stack.getDamage());
			percent = Math.round(100.0F * remaining / stack.getMaxDamage());
			low = percent <= threshold.getValue();
		}
		if (low) {
			if (warned.add(key)) {
				Notifier.info("Low durability: " + stack.getName().getString() + " " + percent + "%",
						Notifier.MODULE_NAME_COLOR);
			}
		} else {
			warned.remove(key);
		}
	}
}
