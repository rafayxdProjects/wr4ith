package com.ghostclient.module.combat;

import com.ghostclient.keybind.Keybind;
import com.ghostclient.module.Category;
import com.ghostclient.module.CompatStatus;
import com.ghostclient.module.Module;
import com.ghostclient.setting.BoolSetting;
import com.ghostclient.setting.NumberSetting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;

/**
 * Switches to the best melee weapon in your hotbar while a target is nearby.
 * Only changes the selected hotbar slot; it never moves or drops items.
 */
public final class AutoWeaponModule extends Module {
	private final NumberSetting range = addSetting(
			new NumberSetting("range", "Target Range", 5.0, 2.0, 8.0, 0.5));
	private final BoolSetting playersOnly = addSetting(
			new BoolSetting("players_only", "Players Only", false));

	public AutoWeaponModule() {
		super("auto_weapon", "AutoWeapon", "Selects your best hotbar weapon while a target is nearby.",
				Category.COMBAT, Keybind.NONE, CompatStatus.UNTESTED);
	}

	@Override
	public void onTick(MinecraftClient client) {
		ClientPlayerEntity player = client.player;
		ClientWorld world = client.world;
		if (player == null || world == null || client.currentScreen != null) {
			return;
		}
		if (!player.isAlive() || player.isSpectator()) {
			return;
		}
		LivingEntity target = CombatHelper.findTarget(player, world, range.getValue(), playersOnly.getValue());
		if (target == null) {
			return;
		}
		PlayerInventory inventory = player.getInventory();
		int selected = inventory.getSelectedSlot();
		int bestSlot = selected;
		int bestScore = score(inventory.getStack(selected));
		for (int i = 0; i < PlayerInventory.HOTBAR_SIZE; i++) {
			if (i == selected) {
				continue;
			}
			int score = score(inventory.getStack(i));
			if (score > bestScore) {
				bestScore = score;
				bestSlot = i;
			}
		}
		if (bestSlot != selected && bestScore > 0) {
			inventory.setSelectedSlot(bestSlot);
		}
	}

	private static int score(ItemStack stack) {
		if (stack == null || stack.isEmpty()) {
			return 0;
		}
		Item item = stack.getItem();
		if (item == Items.NETHERITE_SWORD) {
			return 100;
		}
		if (item == Items.DIAMOND_SWORD) {
			return 90;
		}
		if (item == Items.IRON_SWORD) {
			return 80;
		}
		if (item == Items.STONE_SWORD) {
			return 70;
		}
		if (item == Items.GOLDEN_SWORD) {
			return 60;
		}
		if (item == Items.WOODEN_SWORD) {
			return 50;
		}
		if (item == Items.NETHERITE_AXE) {
			return 45;
		}
		if (item == Items.DIAMOND_AXE) {
			return 40;
		}
		if (item == Items.IRON_AXE) {
			return 35;
		}
		if (item == Items.STONE_AXE) {
			return 30;
		}
		if (item == Items.GOLDEN_AXE) {
			return 25;
		}
		if (item == Items.WOODEN_AXE) {
			return 20;
		}
		if (item == Items.TRIDENT) {
			return 55;
		}
		return 0;
	}
}
