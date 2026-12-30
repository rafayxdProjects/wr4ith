package com.ghostclient.module.anarchy;

import com.ghostclient.module.combat.CombatHelper;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.slot.SlotActionType;

/**
 * Safe inventory actions for the Anarchy modules. Every click goes through the local
 * player's own screen handler with a minimum time gap between actions, so the client
 * never sends a burst of inventory packets. No action runs while a screen is open.
 */
public final class AnarchyInventory {
	/** Minimum time between two inventory actions, in milliseconds. */
	public static final long MIN_CLICK_INTERVAL_MS = 60L;

	private static long lastActionMillis;

	private AnarchyInventory() {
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

	private static boolean beginAction(MinecraftClient client, ClientPlayerEntity player) {
		if (!canUse(client)) {
			return false;
		}
		long now = System.currentTimeMillis();
		if (lastActionMillis != 0L && now - lastActionMillis < MIN_CLICK_INTERVAL_MS) {
			return false;
		}
		lastActionMillis = now;
		return true;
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
		if (!beginAction(client, player)) {
			return false;
		}
		int inventorySlot = CombatHelper.inventoryScreenSlot(inventoryIndex);
		click(client, player, inventorySlot, 0, SlotActionType.PICKUP);
		click(client, player, armorScreenSlot, 0, SlotActionType.PICKUP);
		click(client, player, inventorySlot, 0, SlotActionType.PICKUP);
		return true;
	}

	/** Swaps a main inventory index with a hotbar slot (0-8). */
	public static boolean swapWithHotbar(MinecraftClient client, ClientPlayerEntity player, int inventoryIndex,
			int hotbarSlot) {
		if (inventoryIndex < 9 || inventoryIndex >= PlayerInventory.MAIN_SIZE || hotbarSlot < 0
				|| hotbarSlot >= PlayerInventory.HOTBAR_SIZE) {
			return false;
		}
		if (!beginAction(client, player)) {
			return false;
		}
		click(client, player, CombatHelper.inventoryScreenSlot(inventoryIndex), hotbarSlot,
				SlotActionType.SWAP);
		return true;
	}

	/** Drops a full stack from a main inventory index (0-35). */
	public static boolean dropStack(MinecraftClient client, ClientPlayerEntity player, int inventoryIndex) {
		if (inventoryIndex < 0 || inventoryIndex >= PlayerInventory.MAIN_SIZE) {
			return false;
		}
		ItemStack stack = player.getInventory().getStack(inventoryIndex);
		if (stack.isEmpty()) {
			return false;
		}
		if (!beginAction(client, player)) {
			return false;
		}
		click(client, player, CombatHelper.inventoryScreenSlot(inventoryIndex), 1, SlotActionType.THROW);
		return true;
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
		lastActionMillis = 0L;
	}
}
