package com.ghostclient.module.combat;

import com.ghostclient.keybind.Keybind;
import com.ghostclient.module.Category;
import com.ghostclient.module.Module;
import com.ghostclient.setting.NumberSetting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.AttributeModifiersComponent;
import net.minecraft.component.type.EquippableComponent;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.slot.SlotActionType;

/**
 * Equips better armor pieces from the local player's inventory into empty or weaker slots.
 * Armor value comes from the item's own attribute modifiers, so enchants and materials count.
 */
public final class AutoArmorModule extends Module {
	private static final EquipmentSlot[] ARMOR_SLOTS = {
			EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET
	};
	// PlayerScreenHandler equipment slot ids: 5 helmet, 6 chestplate, 7 leggings, 8 boots.
	private static final int[] SCREEN_SLOTS = {5, 6, 7, 8};

	private final NumberSetting delay = addSetting(
			new NumberSetting("delay", "Delay (ticks)", 2.0, 1.0, 20.0, 1.0));

	private int cooldown;

	public AutoArmorModule() {
		super("auto_armor", "Auto Armor", "Equips the best armor from your inventory.", Category.COMBAT, Keybind.NONE);
	}

	@Override
	protected void onEnabled() {
		cooldown = 0;
	}

	@Override
	protected void onDisabled() {
		cooldown = 0;
	}

	@Override
	public void onTick(MinecraftClient client) {
		if (cooldown > 0) {
			cooldown--;
			return;
		}
		ClientPlayerEntity player = client.player;
		if (player == null || client.world == null || client.interactionManager == null || client.currentScreen != null) {
			return;
		}
		if (!player.isAlive() || player.isSpectator()) {
			return;
		}
		PlayerInventory inventory = player.getInventory();
		for (int slotIndex = 0; slotIndex < ARMOR_SLOTS.length; slotIndex++) {
			EquipmentSlot equipmentSlot = ARMOR_SLOTS[slotIndex];
			double currentValue = armorValue(player.getEquippedStack(equipmentSlot), equipmentSlot);
			int bestIndex = -1;
			double bestValue = currentValue + 0.001;
			for (int i = 0; i < 36; i++) {
				ItemStack stack = inventory.getStack(i);
				if (stack.isEmpty()) {
					continue;
				}
				EquippableComponent equippable = stack.get(DataComponentTypes.EQUIPPABLE);
				if (equippable == null || equippable.slot() != equipmentSlot) {
					continue;
				}
				double value = armorValue(stack, equipmentSlot);
				if (value > bestValue) {
					bestValue = value;
					bestIndex = i;
				}
			}
			if (bestIndex >= 0) {
				int syncId = player.currentScreenHandler.syncId;
				int inventorySlot = CombatHelper.inventoryScreenSlot(bestIndex);
				int armorSlot = SCREEN_SLOTS[slotIndex];
				// Pick up the new piece, place/swap it in the armor slot, then put the old piece back.
				client.interactionManager.clickSlot(syncId, inventorySlot, 0, SlotActionType.PICKUP, player);
				client.interactionManager.clickSlot(syncId, armorSlot, 0, SlotActionType.PICKUP, player);
				client.interactionManager.clickSlot(syncId, inventorySlot, 0, SlotActionType.PICKUP, player);
				cooldown = (int) Math.round(delay.getValue());
				return;
			}
		}
	}

	private static double armorValue(ItemStack stack, EquipmentSlot slot) {
		if (stack.isEmpty()) {
			return 0.0;
		}
		AttributeModifiersComponent modifiers = stack.get(DataComponentTypes.ATTRIBUTE_MODIFIERS);
		if (modifiers == null) {
			return 0.0;
		}
		return modifiers.applyOperations(EntityAttributes.ARMOR, 0.0, slot);
	}
}
