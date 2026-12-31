package com.ghostclient.module.player;

import com.ghostclient.compat.ActionType;
import com.ghostclient.compat.CompatMonitor;
import com.ghostclient.keybind.Keybind;
import com.ghostclient.module.Category;
import com.ghostclient.module.Module;
import com.ghostclient.module.combat.CombatHelper;
import com.ghostclient.setting.ModeSetting;
import com.ghostclient.setting.NumberSetting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.slot.SlotActionType;

/**
 * Sorts the main inventory (not the hotbar) while the inventory screen is open.
 * It uses one safe three-click swap at a time on the local player's own inventory and
 * waits between swaps, so the server can confirm each change.
 */
public final class InventorySortModule extends Module {
	private static final int MAIN_START = 9;
	private static final int MAIN_END = 36;

	private final ModeSetting mode = addSetting(
			new ModeSetting("mode", "Sort By", "Name", "Name", "Count", "Type"));
	private final NumberSetting delay = addSetting(
			new NumberSetting("delay", "Delay (ticks)", 3.0, 1.0, 10.0, 1.0));

	private boolean sorted;
	private int step;
	private int cooldown;

	public InventorySortModule() {
		super("inventory_sort", "InventorySort", "Organizes your main inventory when the inventory screen is open.",
				Category.PLAYER, Keybind.NONE);
	}

	@Override
	protected void onEnabled() {
		reset();
	}

	@Override
	protected void onDisabled() {
		reset();
	}

	@Override
	public void onWorldChange(net.minecraft.client.world.ClientWorld world) {
		reset();
	}

	private void reset() {
		sorted = false;
		step = 0;
		cooldown = 0;
	}

	@Override
	public void onTick(MinecraftClient client) {
		ClientPlayerEntity player = client.player;
		if (player == null || client.world == null || client.interactionManager == null
				|| !(client.currentScreen instanceof InventoryScreen) || !player.isAlive()
				|| player.isSpectator() || player.currentScreenHandler != player.playerScreenHandler) {
			sorted = false;
			step = 0;
			cooldown = 0;
			return;
		}
		if (sorted) {
			return;
		}
		if (cooldown > 0) {
			cooldown--;
			return;
		}
		if (!player.currentScreenHandler.getCursorStack().isEmpty()) {
			return;
		}
		if (!CompatMonitor.allowAction(ActionType.INVENTORY, 0.0)) {
			return;
		}
		if (step >= MAIN_END - MAIN_START) {
			sorted = true;
			return;
		}
		int target = MAIN_START + step;
		int best = target;
		for (int i = target + 1; i < MAIN_END; i++) {
			if (comesBefore(player.getInventory().getStack(i), player.getInventory().getStack(best))) {
				best = i;
			}
		}
		ItemStack source = player.getInventory().getStack(best);
		if (best != target && !source.isEmpty()) {
			int slotA = CombatHelper.inventoryScreenSlot(target);
			int slotB = CombatHelper.inventoryScreenSlot(best);
			click(client, player, slotA);
			click(client, player, slotB);
			click(client, player, slotA);
			cooldown = Math.max(1, (int) Math.round(delay.getValue()) - 1);
		}
		step++;
	}

	private void click(MinecraftClient client, ClientPlayerEntity player, int slot) {
		client.interactionManager.clickSlot(player.currentScreenHandler.syncId, slot, 0, SlotActionType.PICKUP,
				player);
	}

	private boolean comesBefore(ItemStack a, ItemStack b) {
		boolean aEmpty = a.isEmpty();
		boolean bEmpty = b.isEmpty();
		if (aEmpty || bEmpty) {
			return aEmpty && !bEmpty;
		}
		String nameA = a.getName().getString();
		String nameB = b.getName().getString();
		return switch (mode.getValue()) {
			case "Count" -> {
				int byCount = Integer.compare(b.getCount(), a.getCount());
				yield byCount != 0 ? byCount < 0 : nameA.compareToIgnoreCase(nameB) < 0;
			}
			case "Type" -> {
				int byType = a.getItem().getTranslationKey().compareTo(b.getItem().getTranslationKey());
				yield byType != 0 ? byType < 0 : nameA.compareToIgnoreCase(nameB) < 0;
			}
			default -> {
				int byName = nameA.compareToIgnoreCase(nameB);
				yield byName != 0 ? byName < 0 : a.getCount() > b.getCount();
			}
		};
	}
}
