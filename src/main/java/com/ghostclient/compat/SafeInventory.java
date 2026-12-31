package com.ghostclient.compat;

import com.ghostclient.module.combat.CombatHelper;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.slot.SlotActionType;

/**
 * Shared safe inventory actions for the local player's own inventory screen.
 *
 * Every operation checks that no other screen or container is open, asks the compatibility
 * monitor for the active profile gap, and schedules a confirmation check so a server-side
 * rejection is visible in diagnostics. No other player's inventory is ever touched.
 */
public final class SafeInventory {
	/** Base gap between inventory operations, also used when the profile is Off. */
	public static final long BASE_OPERATION_INTERVAL_MS = 60L;

	private SafeInventory() {
	}

	/** True when the local player is in game, has no screen open and uses their own inventory. */
	public static boolean canUse(MinecraftClient client) {
		if (client == null) {
			return false;
		}
		ClientPlayerEntity player = client.player;
		return player != null && client.world != null && client.interactionManager != null
				&& client.currentScreen == null && player.isAlive() && !player.isSpectator()
				&& player.currentScreenHandler == player.playerScreenHandler;
	}

	private static void click(MinecraftClient client, ClientPlayerEntity player, int slot, int button,
			SlotActionType action) {
		client.interactionManager.clickSlot(player.currentScreenHandler.syncId, slot, button, action, player);
	}

	/**
	 * Moves an item from a main inventory index (0-35) into an armor screen slot
	 * (5 helmet, 6 chestplate, 7 leggings, 8 boots) and puts the old piece back.
	 */
	public static boolean swapWithArmor(MinecraftClient client, ClientPlayerEntity player, int inventoryIndex,
			int armorScreenSlot) {
		if (inventoryIndex < 0 || inventoryIndex >= PlayerInventory.MAIN_SIZE) {
			return false;
		}
		if (!canUse(client)) {
			return false;
		}
		ItemStack moved = player.getInventory().getStack(inventoryIndex);
		if (moved.isEmpty() || armorScreenSlot < 5 || armorScreenSlot > 8) {
			return false;
		}
		// The pickup clicks swap with the cursor stack, so a leftover cursor item would corrupt the swap.
		if (!player.currentScreenHandler.getCursorStack().isEmpty()) {
			return false;
		}
		if (!CompatMonitor.allowAction(ActionType.INVENTORY, 0.0)) {
			return false;
		}
		Item movedItem = moved.getItem();
		int inventorySlot = CombatHelper.inventoryScreenSlot(inventoryIndex);
		click(client, player, inventorySlot, 0, SlotActionType.PICKUP);
		click(client, player, armorScreenSlot, 0, SlotActionType.PICKUP);
		click(client, player, inventorySlot, 0, SlotActionType.PICKUP);
		CompatMonitor.expectInventory(client, "armor swap", p -> {
			ItemStack result = p.currentScreenHandler.getSlot(armorScreenSlot).getStack();
			return (!result.isEmpty() && result.isOf(movedItem))
					|| !p.getInventory().getStack(inventoryIndex).isOf(movedItem);
		});
		return true;
	}

	/** Swaps a main inventory index with a hotbar slot (0-8). */
	public static boolean swapWithHotbar(MinecraftClient client, ClientPlayerEntity player, int inventoryIndex,
			int hotbarSlot) {
		if (inventoryIndex < PlayerInventory.HOTBAR_SIZE || inventoryIndex >= PlayerInventory.MAIN_SIZE
				|| hotbarSlot < 0 || hotbarSlot >= PlayerInventory.HOTBAR_SIZE) {
			return false;
		}
		if (!canUse(client)) {
			return false;
		}
		ItemStack moved = player.getInventory().getStack(inventoryIndex);
		if (moved.isEmpty() || !CompatMonitor.allowAction(ActionType.INVENTORY, 0.0)) {
			return false;
		}
		Item movedItem = moved.getItem();
		click(client, player, CombatHelper.inventoryScreenSlot(inventoryIndex), hotbarSlot, SlotActionType.SWAP);
		CompatMonitor.expectInventory(client, "hotbar swap", p -> p.getInventory().getStack(hotbarSlot).isOf(movedItem)
				|| !p.getInventory().getStack(inventoryIndex).isOf(movedItem));
		return true;
	}

	/** Swaps a main inventory index with the offhand slot (button 40 = offhand). */
	public static boolean swapWithOffhand(MinecraftClient client, ClientPlayerEntity player, int inventoryIndex) {
		if (inventoryIndex < 0 || inventoryIndex >= PlayerInventory.MAIN_SIZE) {
			return false;
		}
		if (!canUse(client)) {
			return false;
		}
		ItemStack moved = player.getInventory().getStack(inventoryIndex);
		if (moved.isEmpty() || !CompatMonitor.allowAction(ActionType.INVENTORY, 0.0)) {
			return false;
		}
		Item movedItem = moved.getItem();
		click(client, player, CombatHelper.inventoryScreenSlot(inventoryIndex), 40, SlotActionType.SWAP);
		CompatMonitor.expectInventory(client, "offhand swap", p -> p.getOffHandStack().isOf(movedItem)
				|| !p.getInventory().getStack(inventoryIndex).isOf(movedItem));
		return true;
	}

	/** Drops a full stack from a main inventory index (0-35). */
	public static boolean dropStack(MinecraftClient client, ClientPlayerEntity player, int inventoryIndex) {
		if (inventoryIndex < 0 || inventoryIndex >= PlayerInventory.MAIN_SIZE) {
			return false;
		}
		if (!canUse(client)) {
			return false;
		}
		ItemStack stack = player.getInventory().getStack(inventoryIndex);
		if (stack.isEmpty() || !CompatMonitor.allowAction(ActionType.INVENTORY, 0.0)) {
			return false;
		}
		Item droppedItem = stack.getItem();
		int before = stack.getCount();
		click(client, player, CombatHelper.inventoryScreenSlot(inventoryIndex), 1, SlotActionType.THROW);
		CompatMonitor.expectInventory(client, "inventory drop", p -> {
			ItemStack result = p.getInventory().getStack(inventoryIndex);
			return result.isEmpty() || !result.isOf(droppedItem) || result.getCount() < before;
		});
		return true;
	}
}
