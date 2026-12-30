package com.ghostclient.module.combat;

import com.ghostclient.keybind.Keybind;
import com.ghostclient.module.Category;
import com.ghostclient.module.Module;
import com.ghostclient.setting.BoolSetting;
import com.ghostclient.setting.NumberSetting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;

/**
 * Keeps a Totem of Undying in the offhand by swapping one in from the inventory.
 * Only touches the local player's own inventory.
 */
public final class AutoTotemModule extends Module {
	private final BoolSetting onlyWhenLow = addSetting(
			new BoolSetting("only_low", "Only When Low", false));
	private final NumberSetting threshold = addSetting(
			new NumberSetting("threshold", "Health Threshold", 8.0, 1.0, 20.0, 1.0));
	private final NumberSetting delay = addSetting(
			new NumberSetting("delay", "Delay (ticks)", 4.0, 1.0, 20.0, 1.0));

	private int cooldown;

	public AutoTotemModule() {
		super("auto_totem", "Auto Totem", "Swaps a Totem of Undying into your offhand.", Category.ANARCHY, Keybind.NONE);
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
	public void onWorldChange(net.minecraft.client.world.ClientWorld world) {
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
		if (player.getOffHandStack().isOf(Items.TOTEM_OF_UNDYING)) {
			return;
		}
		if (onlyWhenLow.getValue() && player.getHealth() + player.getAbsorptionAmount() > threshold.getValue()) {
			return;
		}
		// Do not swap the offhand while the player is using the offhand item (for example eating).
		if (player.isUsingItem() && player.getActiveHand() == net.minecraft.util.Hand.OFF_HAND) {
			return;
		}
		PlayerInventory inventory = player.getInventory();
		for (int i = 0; i < 36; i++) {
			ItemStack stack = inventory.getStack(i);
			if (stack.isOf(Items.TOTEM_OF_UNDYING)) {
				CombatHelper.swapWithOffhand(client, player, i);
				cooldown = (int) Math.round(delay.getValue());
				return;
			}
		}
	}
}
