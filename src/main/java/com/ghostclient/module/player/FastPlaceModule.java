package com.ghostclient.module.player;

import com.ghostclient.keybind.Keybind;
import com.ghostclient.mixin.MinecraftClientAccessor;
import com.ghostclient.module.Category;
import com.ghostclient.module.CompatStatus;
import com.ghostclient.module.Module;
import com.ghostclient.setting.NumberSetting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.item.BlockItem;

/**
 * Lowers the client item use cooldown while you hold a block, so blocks can be placed
 * on consecutive ticks. A server can still limit how fast it accepts placements.
 */
public final class FastPlaceModule extends Module {
	private final NumberSetting cooldown = addSetting(
			new NumberSetting("cooldown", "Keep Cooldown (ticks)", 0.0, 0.0, 3.0, 1.0));

	public FastPlaceModule() {
		super("fast_place", "FastPlace", "Places blocks faster by lowering the client place cooldown.",
				Category.PLAYER, Keybind.NONE, CompatStatus.UNTESTED);
	}

	@Override
	public void onTick(MinecraftClient client) {
		if (client == null || client.player == null || client.currentScreen != null) {
			return;
		}
		ClientPlayerEntity player = client.player;
		if (!(player.getMainHandStack().getItem() instanceof BlockItem)) {
			return;
		}
		if (!(client instanceof MinecraftClientAccessor accessor)) {
			return;
		}
		int target = (int) Math.round(cooldown.getValue());
		if (accessor.ghostclient$getItemUseCooldown() > target) {
			accessor.ghostclient$setItemUseCooldown(target);
		}
	}
}
