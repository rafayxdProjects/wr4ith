package com.ghostclient.module.combat;

import com.ghostclient.GhostClient;
import com.ghostclient.combat.CombatManager;
import com.ghostclient.keybind.Keybind;
import com.ghostclient.module.Category;
import com.ghostclient.module.Module;
import com.ghostclient.setting.BoolSetting;
import com.ghostclient.setting.ModeSetting;
import com.ghostclient.setting.NumberSetting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;

/**
 * Places a block at the player's own feet position to burrow into the ground.
 * Runs only while the player stands on a solid block and the feet space is replaceable.
 */
public final class BurrowModule extends Module {
	private final ModeSetting block = addSetting(
			new ModeSetting("block", "Block", SurroundModule.BLOCK_OBSIDIAN,
					SurroundModule.BLOCK_OBSIDIAN, SurroundModule.BLOCK_CRYING, SurroundModule.BLOCK_ENDER_CHEST));
	private final BoolSetting onGround = addSetting(
			new BoolSetting("on_ground", "Only On Ground", true));
	private final NumberSetting delay = addSetting(
			new NumberSetting("delay", "Delay (ms)", 150.0, 50.0, 1000.0, 50.0));

	private long nextActionNanos;

	public BurrowModule() {
		super("burrow", "Burrow",
				"Places a block at your feet to burrow. Use only in private testing worlds.",
				Category.COMBAT, Keybind.NONE);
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
		if (!CombatHelper.canAct(client)) {
			return;
		}
		long now = System.nanoTime();
		if (now < nextActionNanos) {
			return;
		}
		ClientPlayerEntity player = client.player;
		ClientWorld world = client.world;
		if (onGround.getValue() && !player.isOnGround()) {
			return;
		}
		BlockPos feet = player.getBlockPos();
		if (!CombatHelper.isReplaceable(world, feet) || !CombatHelper.isSolid(world, feet.down())) {
			return;
		}
		Hand hand = CombatHelper.selectItem(player, SurroundModule.blockFilter(block.getValue()));
		if (hand == null) {
			return;
		}
		CombatManager combat = GhostClient.get() == null ? null : GhostClient.get().getCombatManager();
		if (combat != null && !combat.tryClaimAction(getId())) {
			return;
		}
		nextActionNanos = now + (long) (delay.getValue() * 1_000_000.0);
		CombatHelper.tryPlaceAt(client, player, world, feet, hand);
	}
}
