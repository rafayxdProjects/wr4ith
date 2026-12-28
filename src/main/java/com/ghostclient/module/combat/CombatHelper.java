package com.ghostclient.module.combat;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.decoration.ArmorStandEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.util.Hand;

/**
 * Shared helpers for combat modules: target search and simple inventory actions.
 */
public final class CombatHelper {
	private CombatHelper() {
	}

	/** Nearest living, attackable target within range (block distance). */
	public static LivingEntity findTarget(ClientPlayerEntity player, ClientWorld world, double range, boolean playersOnly) {
		double bestSq = range * range;
		LivingEntity best = null;
		for (Entity entity : world.getEntities()) {
			if (!(entity instanceof LivingEntity living) || living == player) {
				continue;
			}
			if (living instanceof ArmorStandEntity || !living.isAlive() || living.isRemoved() || living.isSpectator()) {
				continue;
			}
			if (playersOnly && !(living instanceof PlayerEntity)) {
				continue;
			}
			double distanceSq = living.squaredDistanceTo(player);
			if (distanceSq <= bestSq) {
				bestSq = distanceSq;
				best = living;
			}
		}
		return best;
	}

	/** Maps a main-inventory index (0-35) to its slot id in the player screen handler. */
	public static int inventoryScreenSlot(int inventoryIndex) {
		return inventoryIndex < 9 ? inventoryIndex + 36 : inventoryIndex;
	}

	/** Swaps a main-inventory slot with the offhand slot (button 40 = offhand). */
	public static void swapWithOffhand(MinecraftClient client, ClientPlayerEntity player, int inventoryIndex) {
		client.interactionManager.clickSlot(player.currentScreenHandler.syncId, inventoryScreenSlot(inventoryIndex),
				40, SlotActionType.SWAP, player);
	}

	/** Returns a hand that holds the given item, or null. */
	public static Hand handHolding(ClientPlayerEntity player, Item item, boolean allowOffhand) {
		if (player.getMainHandStack().isOf(item)) {
			return Hand.MAIN_HAND;
		}
		if (allowOffhand && player.getOffHandStack().isOf(item)) {
			return Hand.OFF_HAND;
		}
		return null;
	}

	/** Returns a hand that does not hold the given item, or null if both hands hold it. */
	public static Hand handNotHolding(ClientPlayerEntity player, Item item) {
		if (!player.getMainHandStack().isOf(item)) {
			return Hand.MAIN_HAND;
		}
		if (!player.getOffHandStack().isOf(item)) {
			return Hand.OFF_HAND;
		}
		return null;
	}
}
