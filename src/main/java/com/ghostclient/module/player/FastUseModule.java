package com.ghostclient.module.player;

import com.ghostclient.keybind.Keybind;
import com.ghostclient.mixin.LivingEntityAccessor;
import com.ghostclient.module.Category;
import com.ghostclient.module.CompatStatus;
import com.ghostclient.module.Module;
import com.ghostclient.setting.BoolSetting;
import com.ghostclient.setting.NumberSetting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.consume.UseAction;

/**
 * Shortens the local use time of food and potions. It lowers the client item use
 * counter faster than vanilla. The server keeps its own counter, so a server with
 * item use checks can ignore the faster finish. It sends no extra packets.
 */
public final class FastUseModule extends Module {
	private final NumberSetting speed = addSetting(
			new NumberSetting("speed", "Speed", 3.0, 1.0, 8.0, 0.5));
	private final BoolSetting onlyConsumables = addSetting(
			new BoolSetting("only_consumables", "Only Food And Potions", true));

	public FastUseModule() {
		super("fast_use", "FastUse", "Uses food and potions faster on the client.",
				Category.PLAYER, Keybind.NONE, CompatStatus.UNTESTED);
	}

	@Override
	public void onTick(MinecraftClient client) {
		ClientPlayerEntity player = client.player;
		if (player == null || client.world == null || client.currentScreen != null
				|| !player.isAlive() || player.isSpectator() || !player.isUsingItem()) {
			return;
		}
		ItemStack active = player.getActiveItem();
		if (active.isEmpty()) {
			return;
		}
		UseAction action = active.getUseAction();
		if (onlyConsumables.getValue() && action != UseAction.EAT && action != UseAction.DRINK) {
			return;
		}
		int extra = (int) Math.round(speed.getValue() - 1.0);
		if (extra <= 0) {
			return;
		}
		int remaining = player.getItemUseTimeLeft();
		if (remaining <= 1) {
			return;
		}
		int next = Math.max(1, remaining - extra);
		if (next != remaining && player instanceof LivingEntityAccessor accessor) {
			accessor.ghostclient$setItemUseTimeLeft(next);
		}
	}
}
