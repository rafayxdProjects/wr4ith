package com.ghostclient.module.anarchy;

import com.ghostclient.keybind.Keybind;
import com.ghostclient.module.Category;
import com.ghostclient.module.Module;
import com.ghostclient.setting.BoolSetting;
import com.ghostclient.setting.ModeSetting;
import com.ghostclient.setting.NumberSetting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;

/**
 * Small inventory helpers: refills empty hotbar slots with the same item from the main
 * inventory, and can drop common junk items. Uses safe clicks on your own inventory.
 */
public final class InventoryUtilitiesModule extends Module {
	private static final String JUNK_COMMON = "Common Junk";
	private static final String JUNK_ARROWS = "Arrows";
	private static final String JUNK_BOTH = "Both";

	private final BoolSetting autoRefill = addSetting(
			new BoolSetting("auto_refill", "Auto Refill Hotbar", true));
	private final BoolSetting dropJunk = addSetting(
			new BoolSetting("drop_junk", "Drop Junk", false));
	private final ModeSetting junkMode = addSetting(
			new ModeSetting("junk_mode", "Junk Filter", JUNK_COMMON, JUNK_COMMON, JUNK_ARROWS, JUNK_BOTH));
	private final NumberSetting delay = addSetting(
			new NumberSetting("delay", "Delay (ticks)", 2.0, 1.0, 10.0, 1.0));

	private final Item[] hotbarMemory = new Item[PlayerInventory.HOTBAR_SIZE];
	private int cooldown;

	public InventoryUtilitiesModule() {
		super("inventory_utilities", "Inventory Utilities",
				"Refills empty hotbar slots from your inventory and can drop junk items.",
				Category.ANARCHY, Keybind.NONE);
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
	public void onWorldChange(ClientWorld world) {
		reset();
	}

	private void reset() {
		for (int i = 0; i < hotbarMemory.length; i++) {
			hotbarMemory[i] = null;
		}
		cooldown = 0;
		AnarchyInventory.reset();
	}

	@Override
	public void onTick(MinecraftClient client) {
		if (cooldown > 0) {
			cooldown--;
			return;
		}
		if (!AnarchyInventory.canUse(client)) {
			return;
		}
		ClientPlayerEntity player = client.player;
		if (player == null) {
			return;
		}
		PlayerInventory inventory = player.getInventory();

		if (dropJunk.getValue() && dropOneJunk(client, player, inventory)) {
			cooldown = (int) Math.round(delay.getValue());
			return;
		}
		if (autoRefill.getValue()) {
			for (int hotbar = 0; hotbar < PlayerInventory.HOTBAR_SIZE; hotbar++) {
				ItemStack stack = inventory.getStack(hotbar);
				if (!stack.isEmpty()) {
					hotbarMemory[hotbar] = stack.getItem();
					continue;
				}
				Item wanted = hotbarMemory[hotbar];
				if (wanted == null) {
					continue;
				}
				int source = AnarchyInventory.findItem(inventory, wanted, PlayerInventory.HOTBAR_SIZE,
						PlayerInventory.MAIN_SIZE);
				if (source >= 0 && AnarchyInventory.swapWithHotbar(client, player, source, hotbar)) {
					hotbarMemory[hotbar] = null;
					cooldown = (int) Math.round(delay.getValue());
					return;
				}
			}
		}
	}

	private boolean dropOneJunk(MinecraftClient client, ClientPlayerEntity player, PlayerInventory inventory) {
		for (int i = 0; i < PlayerInventory.MAIN_SIZE; i++) {
			ItemStack stack = inventory.getStack(i);
			if (stack.isEmpty()) {
				continue;
			}
			if (isJunk(stack.getItem()) && AnarchyInventory.dropStack(client, player, i)) {
				return true;
			}
		}
		return false;
	}

	private boolean isJunk(Item item) {
		String filter = junkMode.getValue();
		boolean common = JUNK_COMMON.equals(filter) || JUNK_BOTH.equals(filter);
		boolean arrows = JUNK_ARROWS.equals(filter) || JUNK_BOTH.equals(filter);
		if (arrows && (item == Items.ARROW || item == Items.SPECTRAL_ARROW || item == Items.TIPPED_ARROW)) {
			return true;
		}
		if (!common) {
			return false;
		}
		return item == Items.ROTTEN_FLESH || item == Items.WHEAT_SEEDS || item == Items.BEETROOT_SEEDS
				|| item == Items.MELON_SEEDS || item == Items.PUMPKIN_SEEDS || item == Items.SPIDER_EYE
				|| item == Items.POISONOUS_POTATO || item == Items.BOWL;
	}
}
