package com.ghostclient.module.player;

import com.ghostclient.compat.ActionType;
import com.ghostclient.compat.CompatMonitor;
import com.ghostclient.keybind.Keybind;
import com.ghostclient.module.Category;
import com.ghostclient.module.CompatStatus;
import com.ghostclient.module.Module;
import com.ghostclient.module.combat.CombatHelper;
import com.ghostclient.setting.NumberSetting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Hand;

/**
 * Starts eating food from your hotbar or offhand when your hunger is low. It uses the
 * normal item use path, so the server sees a regular eating action.
 */
public final class AutoEatModule extends Module {
	private final NumberSetting hunger = addSetting(
			new NumberSetting("hunger", "Min Hunger", 14.0, 1.0, 19.0, 1.0));

	public AutoEatModule() {
		super("auto_eat", "AutoEat", "Eats food from your hotbar or offhand when hunger is low.",
				Category.PLAYER, Keybind.NONE, CompatStatus.UNTESTED);
	}

	@Override
	public void onTick(MinecraftClient client) {
		if (!CombatHelper.canAct(client)) {
			return;
		}
		ClientPlayerEntity player = client.player;
		if (!player.isAlive() || player.isUsingItem()) {
			return;
		}
		if (player.getHungerManager().getFoodLevel() > Math.round(hunger.getValue())) {
			return;
		}
		Hand hand = CombatHelper.selectItem(player, AutoEatModule::isFood);
		if (hand == null) {
			return;
		}
		if (!CompatMonitor.allowAction(ActionType.ITEM_USE, 0.0)) {
			return;
		}
		client.interactionManager.interactItem(player, hand);
	}

	private static boolean isFood(ItemStack stack) {
		return stack != null && !stack.isEmpty() && stack.contains(DataComponentTypes.FOOD);
	}
}
