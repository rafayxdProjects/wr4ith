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
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.Entity;
import net.minecraft.entity.projectile.FishingBobberEntity;
import net.minecraft.item.Items;
import net.minecraft.util.Hand;

/**
 * Casts a fishing rod, watches your bobber, reels in when it dips, and casts again.
 * Every cast and reel uses the normal item use path through the compatibility gate.
 */
public final class AutoFishModule extends Module {
	private final NumberSetting reelDelay = addSetting(
			new NumberSetting("reel_delay", "Reel Delay (ticks)", 2.0, 0.0, 10.0, 1.0));
	private final NumberSetting recastDelay = addSetting(
			new NumberSetting("recast_delay", "Recast Delay (ticks)", 20.0, 5.0, 60.0, 5.0));

	private int reelTicks = -1;
	private int recastTicks;

	public AutoFishModule() {
		super("auto_fish", "AutoFish", "Casts, reels in on a bite, and casts again automatically.",
				Category.PLAYER, Keybind.NONE, CompatStatus.UNTESTED);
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
		reelTicks = -1;
		recastTicks = 0;
	}

	@Override
	public void onTick(MinecraftClient client) {
		if (!CombatHelper.canAct(client)) {
			return;
		}
		ClientPlayerEntity player = client.player;
		ClientWorld world = client.world;
		FishingBobberEntity bobber = findBobber(player, world);
		if (bobber != null) {
			if (reelTicks >= 0) {
				reelTicks--;
				if (reelTicks < 0) {
					useRod(client, player);
					recastTicks = Math.max(1, (int) Math.round(recastDelay.getValue()));
				}
				return;
			}
			if (bobber.getVelocity().y < -0.08) {
				reelTicks = Math.max(0, (int) Math.round(reelDelay.getValue()));
			}
			return;
		}
		if (reelTicks >= 0) {
			return;
		}
		if (recastTicks > 0) {
			recastTicks--;
			return;
		}
		if (useRod(client, player)) {
			recastTicks = 20;
		}
	}

	private static FishingBobberEntity findBobber(ClientPlayerEntity player, ClientWorld world) {
		for (Entity entity : world.getEntities()) {
			if (entity instanceof FishingBobberEntity bobber && bobber.getPlayerOwner() == player) {
				return bobber;
			}
		}
		return null;
	}

	private static boolean useRod(MinecraftClient client, ClientPlayerEntity player) {
		Hand hand = CombatHelper.handHolding(player, Items.FISHING_ROD, true);
		if (hand == null) {
			hand = CombatHelper.selectItem(player, stack -> stack.isOf(Items.FISHING_ROD));
		}
		if (hand == null) {
			return false;
		}
		if (!CompatMonitor.allowAction(ActionType.ITEM_USE, 0.0)) {
			return false;
		}
		client.interactionManager.interactItem(player, hand);
		return true;
	}
}
