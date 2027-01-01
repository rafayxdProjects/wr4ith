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
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;

/**
 * Drops junk items from your own inventory one stack at a time. The drop uses the shared
 * safe inventory click path and waits between drops so the server can confirm each one.
 * The filter is off by default. Check the filter before you enable it.
 */
public final class InventoryCleanerModule extends Module {
	private final BoolSetting commonJunk = addSetting(
			new BoolSetting("common_junk", "Drop Common Junk", true));
	private final BoolSetting extraJunk = addSetting(
			new BoolSetting("extra_junk", "Drop Extra Junk", false));
	private final NumberSetting delay = addSetting(
			new NumberSetting("delay", "Delay (ticks)", 4.0, 1.0, 20.0, 1.0));

	private int cooldown;

	public InventoryCleanerModule() {
		super("inventory_cleaner", "InventoryCleaner", "Drops junk items from your inventory.",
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
		if (!SafeInventory.canUse(client)) {
			return;
		}
		ClientPlayerEntity player = client.player;
		PlayerInventory inventory = player.getInventory();
		for (int i = 0; i < PlayerInventory.MAIN_SIZE; i++) {
			ItemStack stack = inventory.getStack(i);
			if (stack.isEmpty()) {
				continue;
			}
			if (!isJunk(stack.getItem())) {
				continue;
			}
			if (SafeInventory.dropStack(client, player, i)) {
				cooldown = Math.max(1, (int) Math.round(delay.getValue())) - 1;
			}
			return;
		}
	}

	private boolean isJunk(Item item) {
		if (commonJunk.getValue() && isCommonJunk(item)) {
			return true;
		}
		return extraJunk.getValue() && isExtraJunk(item);
	}

	private static boolean isCommonJunk(Item item) {
		return item == Items.ROTTEN_FLESH || item == Items.WHEAT_SEEDS || item == Items.BEETROOT_SEEDS
				|| item == Items.MELON_SEEDS || item == Items.PUMPKIN_SEEDS || item == Items.SPIDER_EYE
				|| item == Items.POISONOUS_POTATO || item == Items.BOWL;
	}

	private static boolean isExtraJunk(Item item) {
		return item == Items.DIRT || item == Items.GRAVEL || item == Items.FLINT || item == Items.STICK
				|| item == Items.FEATHER || item == Items.EGG || item == Items.LEATHER || item == Items.STRING
				|| item == Items.BONE;
	}
}
