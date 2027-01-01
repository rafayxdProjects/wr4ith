package com.ghostclient.module.player;

import com.ghostclient.compat.SafeInventory;
import com.ghostclient.keybind.Keybind;
import com.ghostclient.module.Category;
import com.ghostclient.module.CompatStatus;
import com.ghostclient.module.Module;
import com.ghostclient.setting.BoolSetting;
import com.ghostclient.setting.NumberSetting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;

/**
 * Restocks a hotbar slot with the same item from your main inventory when its stack
 * count is at or below the chosen threshold. It uses the shared safe hotbar swap and
 * waits between swaps so the server can confirm each move.
 */
public final class InventoryTweaksModule extends Module {
	private final BoolSetting refill = addSetting(
			new BoolSetting("refill", "Restock Hotbar", true));
	private final NumberSetting threshold = addSetting(
			new NumberSetting("threshold", "Restock At", 8.0, 1.0, 32.0, 1.0));
	private final NumberSetting delay = addSetting(
			new NumberSetting("delay", "Delay (ticks)", 3.0, 1.0, 20.0, 1.0));

	private int cooldown;

	public InventoryTweaksModule() {
		super("inventory_tweaks", "InventoryTweaks", "Restocks low hotbar stacks from your main inventory.",
				Category.PLAYER, Keybind.NONE, CompatStatus.UNTESTED);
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
	public void onWorldChange(ClientWorld world) {
		cooldown = 0;
	}

	@Override
	public void onTick(MinecraftClient client) {
		if (cooldown > 0) {
			cooldown--;
			return;
		}
		if (!refill.getValue() || !SafeInventory.canUse(client)) {
			return;
		}
		ClientPlayerEntity player = client.player;
		PlayerInventory inventory = player.getInventory();
		int limit = (int) Math.round(threshold.getValue());
		for (int hotbar = 0; hotbar < PlayerInventory.HOTBAR_SIZE; hotbar++) {
			ItemStack stack = inventory.getStack(hotbar);
			if (stack.isEmpty() || stack.getCount() > limit || !stack.isStackable()) {
				continue;
			}
			int source = findSource(inventory, stack, hotbar);
			if (source >= 0 && SafeInventory.swapWithHotbar(client, player, source, hotbar)) {
				cooldown = Math.max(1, (int) Math.round(delay.getValue())) - 1;
				return;
			}
		}
	}

	private static int findSource(PlayerInventory inventory, ItemStack hotbarStack, int hotbarSlot) {
		for (int i = PlayerInventory.HOTBAR_SIZE; i < PlayerInventory.MAIN_SIZE; i++) {
			if (i == hotbarSlot) {
				continue;
			}
			ItemStack candidate = inventory.getStack(i);
			if (!candidate.isEmpty() && candidate.getItem() == hotbarStack.getItem()
					&& candidate.getCount() > hotbarStack.getCount()) {
				return i;
			}
		}
		return -1;
	}
}
