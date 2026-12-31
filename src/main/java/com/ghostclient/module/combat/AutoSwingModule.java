package com.ghostclient.module.combat;

import com.ghostclient.keybind.Keybind;
import com.ghostclient.module.Category;
import com.ghostclient.module.Module;
import com.ghostclient.setting.BoolSetting;
import com.ghostclient.setting.NumberSetting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.util.Hand;

public final class AutoSwingModule extends Module {
	private final NumberSetting delay = addSetting(
			new NumberSetting("delay", "Delay", 250.0, 50.0, 1000.0, 25.0));
	private final BoolSetting onlyReady = addSetting(
			new BoolSetting("only_ready", "Only When Ready", true));
	private final BoolSetting weaponsOnly = addSetting(
			new BoolSetting("weapons_only", "Weapons Only", false));

	private long nextSwingNanos;

	public AutoSwingModule() {
		super("auto_swing", "Auto Swing", "Swings your hand automatically.", Category.COMBAT, Keybind.NONE);
	}

	@Override
	protected void onEnabled() {
		nextSwingNanos = 0L;
	}

	@Override
	protected void onDisabled() {
		nextSwingNanos = 0L;
	}

	@Override
	public void onWorldChange(ClientWorld world) {
		nextSwingNanos = 0L;
	}

	@Override
	public void onTick(MinecraftClient client) {
		ClientPlayerEntity player = client.player;
		if (player == null || client.world == null || client.currentScreen != null) {
			return;
		}
		if (!player.isAlive() || player.isSpectator()) {
			return;
		}

		long now = System.nanoTime();
		if (now < nextSwingNanos) {
			return;
		}
		if (onlyReady.getValue() && player.getAttackCooldownProgress(0.0F) < 1.0F) {
			return;
		}
		if (weaponsOnly.getValue() && !isWeapon(player.getMainHandStack())) {
			return;
		}

		player.swingHand(Hand.MAIN_HAND);
		nextSwingNanos = now + (long) (delay.getValue() * 1_000_000.0);
	}

	private static boolean isWeapon(ItemStack stack) {
		return !stack.isEmpty()
				&& (stack.isIn(ItemTags.SWORDS) || stack.isIn(ItemTags.AXES) || stack.isIn(ItemTags.SPEARS));
	}
}
