package com.ghostclient.module.anarchy;

import com.ghostclient.compat.CompatMonitor;
import com.ghostclient.compat.SafeInventory;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

/**
 * Safe inventory actions for the Anarchy modules. The shared implementation lives in
 * {@link SafeInventory}; this class keeps the existing module-facing API.
 */
public final class AnarchyInventory {
	/** Minimum time between two inventory operations, in milliseconds. */
	public static final long MIN_CLICK_INTERVAL_MS = SafeInventory.BASE_OPERATION_INTERVAL_MS;

	private AnarchyInventory() {
	}

	/** True when the local player is in game, has no screen open and uses their own inventory. */
	public static boolean canUse(MinecraftClient client) {
		return SafeInventory.canUse(client);
	}

	/**
	 * Moves an item from a main inventory index (0-35) into an armor screen slot
	 * (5 helmet, 6 chestplate, 7 leggings, 8 boots) and puts the old piece back.
	 */
	public static boolean swapWithArmor(MinecraftClient client, ClientPlayerEntity player, int inventoryIndex,
			int armorScreenSlot) {
		return SafeInventory.swapWithArmor(client, player, inventoryIndex, armorScreenSlot);
	}

	/** Swaps a main inventory index with a hotbar slot (0-8). */
	public static boolean swapWithHotbar(MinecraftClient client, ClientPlayerEntity player, int inventoryIndex,
			int hotbarSlot) {
		return SafeInventory.swapWithHotbar(client, player, inventoryIndex, hotbarSlot);
	}

	/** Drops a full stack from a main inventory index (0-35). */
	public static boolean dropStack(MinecraftClient client, ClientPlayerEntity player, int inventoryIndex) {
		return SafeInventory.dropStack(client, player, inventoryIndex);
	}

	/** Finds the first main inventory index that holds the given item, or -1. */
	public static int findItem(PlayerInventory inventory, Item item, int start, int end) {
		for (int i = start; i < end; i++) {
			ItemStack stack = inventory.getStack(i);
			if (!stack.isEmpty() && stack.isOf(item)) {
				return i;
			}
		}
		return -1;
	}

	/** Clears the time gap on module disable or world change. */
	public static void reset() {
		CompatMonitor.resetInventoryTimer();
	}
}
