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
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;

/**
 * Traps the combat target with blocks around its feet, head and above its head. Blocks
 * are only placed within reach and never where the local player stands.
 */
public final class AutoTrapModule extends Module {
	private static final BlockPos[] RING = {
			new BlockPos(1, 0, 0), new BlockPos(-1, 0, 0), new BlockPos(0, 0, 1), new BlockPos(0, 0, -1)
	};

	private final NumberSetting range = addSetting(
			new NumberSetting("range", "Target Range", 4.5, 2.0, 6.0, 0.5));
	private final BoolSetting playersOnly = addSetting(
			new BoolSetting("players_only", "Players Only", false));
	private final ModeSetting block = addSetting(
			new ModeSetting("block", "Block", SurroundModule.BLOCK_OBSIDIAN,
					SurroundModule.BLOCK_OBSIDIAN, SurroundModule.BLOCK_CRYING, SurroundModule.BLOCK_ENDER_CHEST));
	private final BoolSetting trapTop = addSetting(
			new BoolSetting("top", "Trap Top", true));
	private final NumberSetting delay = addSetting(
			new NumberSetting("delay", "Delay (ms)", 75.0, 0.0, 500.0, 25.0));

	private long nextActionNanos;

	public AutoTrapModule() {
		super("auto_trap", "Auto Trap",
				"Places blocks around the combat target to trap it. Use only in private testing worlds.",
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
		CombatManager combat = GhostClient.get() == null ? null : GhostClient.get().getCombatManager();
		LivingEntity target = combat != null
				? combat.getTargetFor(this, player, world, range.getValue(), playersOnly.getValue())
				: CombatHelper.findTarget(player, world, range.getValue(), playersOnly.getValue());
		if (target == null) {
			return;
		}
		BlockPos targetPos = target.getBlockPos();
		BlockPos selfPos = player.getBlockPos();
		BlockPos candidate = null;
		search:
		for (int layer = 0; layer < 2; layer++) {
			for (BlockPos offset : RING) {
				BlockPos pos = targetPos.add(offset.getX(), layer, offset.getZ());
				if (pos.equals(selfPos) || pos.equals(selfPos.up())) {
					continue;
				}
				if (CombatHelper.isReplaceable(world, pos)) {
					candidate = pos;
					break search;
				}
			}
		}
		if (candidate == null && trapTop.getValue()) {
			BlockPos top = targetPos.up(2);
			if (!top.equals(selfPos) && !top.equals(selfPos.up()) && CombatHelper.isReplaceable(world, top)) {
				candidate = top;
			}
		}
		if (candidate == null) {
			nextActionNanos = now + delayNanos();
			return;
		}
		// Select the block only after a valid placement spot was found.
		Hand hand = CombatHelper.selectItem(player, SurroundModule.blockFilter(block.getValue()));
		if (hand == null) {
			return;
		}
		if (combat != null && !combat.tryClaimAction(getId())) {
			return;
		}
		// One placement attempt per delay, so no more than one interact packet is sent.
		CombatHelper.tryPlaceAt(client, player, world, candidate, hand);
		nextActionNanos = now + delayNanos();
	}

	private long delayNanos() {
		return (long) (delay.getValue() * 1_000_000.0);
	}
}
