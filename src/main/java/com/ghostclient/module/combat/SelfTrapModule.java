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
 * Closes the player in completely: a block ring at the feet, a ring at head level and an
 * optional ceiling above the head. Places at most one block per delay.
 */
public final class SelfTrapModule extends Module {
	private static final BlockPos[] RING = {
			new BlockPos(1, 0, 0), new BlockPos(-1, 0, 0), new BlockPos(0, 0, 1), new BlockPos(0, 0, -1)
	};

	private final ModeSetting block = addSetting(
			new ModeSetting("block", "Block", SurroundModule.BLOCK_OBSIDIAN,
					SurroundModule.BLOCK_OBSIDIAN, SurroundModule.BLOCK_CRYING, SurroundModule.BLOCK_ENDER_CHEST));
	private final BoolSetting ceiling = addSetting(
			new BoolSetting("ceiling", "Ceiling", true));
	private final NumberSetting delay = addSetting(
			new NumberSetting("delay", "Delay (ms)", 50.0, 0.0, 500.0, 25.0));

	private long nextActionNanos;

	public SelfTrapModule() {
		super("self_trap", "Self Trap",
				"Places blocks around you, above your head, to trap yourself safely.",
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
		Hand hand = CombatHelper.selectItem(player, SurroundModule.blockFilter(block.getValue()));
		if (hand == null) {
			return;
		}
		CombatManager combat = GhostClient.get() == null ? null : GhostClient.get().getCombatManager();
		BlockPos feet = player.getBlockPos();
		for (int layer = 0; layer < 2; layer++) {
			for (BlockPos offset : RING) {
				BlockPos pos = feet.add(offset.getX(), layer, offset.getZ());
				if (!CombatHelper.isReplaceable(world, pos)) {
					continue;
				}
				if (combat != null && !combat.tryClaimAction(getId())) {
					return;
				}
				// One placement attempt per delay, so no more than one interact packet is sent.
				CombatHelper.tryPlaceAt(client, player, world, pos, hand);
				nextActionNanos = now + delayNanos();
				return;
			}
		}
		if (ceiling.getValue()) {
			BlockPos top = feet.up(2);
			if (CombatHelper.isReplaceable(world, top)) {
				if (combat != null && !combat.tryClaimAction(getId())) {
					return;
				}
				CombatHelper.tryPlaceAt(client, player, world, top, hand);
			}
		}
		nextActionNanos = now + delayNanos();
	}

	private long delayNanos() {
		return (long) (delay.getValue() * 1_000_000.0);
	}
}
