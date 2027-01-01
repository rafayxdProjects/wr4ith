package com.ghostclient.module.combat;

import com.ghostclient.compat.SafeInventory;
import com.ghostclient.keybind.Keybind;
import com.ghostclient.module.Category;
import com.ghostclient.module.CompatStatus;
import com.ghostclient.module.Module;
import com.ghostclient.setting.ModeSetting;
import com.ghostclient.setting.NumberSetting;
import java.util.function.Predicate;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;

/**
 * Keeps a chosen item in your offhand by swapping it with a matching item from your own
 * inventory through the shared safe inventory path.
 */
public final class OffhandModule extends Module {
	private static final String TOTEM = "Totem";
	private static final String GOLDEN_APPLE = "Golden Apple";
	private static final String SHIELD = "Shield";

	private final ModeSetting item = addSetting(
			new ModeSetting("item", "Item", TOTEM, TOTEM, GOLDEN_APPLE, SHIELD));
	private final NumberSetting delay = addSetting(
			new NumberSetting("delay", "Delay (ms)", 250.0, 100.0, 1000.0, 50.0));

	private long nextActionNanos;

	public OffhandModule() {
		super("offhand", "Offhand", "Keeps a chosen item in your offhand from your inventory.",
				Category.COMBAT, Keybind.NONE, CompatStatus.UNTESTED);
	}

	@Override
	protected void onEnabled() {
		nextActionNanos = 0L;
	}

	@Override
	protected void onDisabled() {
		nextActionNanos = 0L;
	}

	@Override
	public void onTick(MinecraftClient client) {
		if (!SafeInventory.canUse(client)) {
			return;
		}
		long now = System.nanoTime();
		if (now < nextActionNanos) {
			return;
		}
		ClientPlayerEntity player = client.player;
		Predicate<ItemStack> filter = filter(item.getValue());
		if (filter.test(player.getOffHandStack())) {
			return;
		}
		PlayerInventory inventory = player.getInventory();
		int found = -1;
		for (int i = 0; i < PlayerInventory.MAIN_SIZE; i++) {
			if (filter.test(inventory.getStack(i))) {
				found = i;
				break;
			}
		}
		nextActionNanos = now + (long) (delay.getValue() * 1_000_000.0);
		if (found >= 0) {
			SafeInventory.swapWithOffhand(client, player, found);
		}
	}

	private static Predicate<ItemStack> filter(String mode) {
		Item target = switch (mode) {
			case GOLDEN_APPLE -> Items.GOLDEN_APPLE;
			case SHIELD -> Items.SHIELD;
			default -> Items.TOTEM_OF_UNDYING;
		};
		return stack -> stack != null && !stack.isEmpty() && stack.isOf(target);
	}
}
