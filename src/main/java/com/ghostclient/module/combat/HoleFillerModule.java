package com.ghostclient.module.combat;

import com.ghostclient.GhostClient;
import com.ghostclient.combat.CombatManager;
import com.ghostclient.keybind.Keybind;
import com.ghostclient.module.Category;
import com.ghostclient.module.CompatStatus;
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
 * Fills safe holes near the combat target with a blast resistant block. A hole is a free
 * two-block space with a solid floor and solid walls on all four sides.
 */
public final class HoleFillerModule extends Module {
	private static final BlockPos[] SIDES = {
			new BlockPos(1, 0, 0), new BlockPos(-1, 0, 0), new BlockPos(0, 0, 1), new BlockPos(0, 0, -1)
	};

	private final NumberSetting range = addSetting(
			new NumberSetting("range", "Target Range", 4.5, 2.0, 6.0, 0.5));
	private final NumberSetting radius = addSetting(
			new NumberSetting("radius", "Hole Radius", 2.0, 1.0, 4.0, 1.0));
	private final BoolSetting playersOnly = addSetting(
			new BoolSetting("players_only", "Players Only", false));
	private final ModeSetting block = addSetting(
			new ModeSetting("block", "Block", SurroundModule.BLOCK_OBSIDIAN,
					SurroundModule.BLOCK_OBSIDIAN, SurroundModule.BLOCK_CRYING, SurroundModule.BLOCK_ENDER_CHEST));
	private final NumberSetting delay = addSetting(
			new NumberSetting("delay", "Delay (ms)", 100.0, 0.0, 500.0, 25.0));

	private long nextActionNanos;

	public HoleFillerModule() {
		super("hole_filler", "Hole Filler", "Fills safe holes near the target with blocks.",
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
		BlockPos selfPos = player.getBlockPos();
		BlockPos candidate = findHole(world, target.getBlockPos(), (int) Math.round(radius.getValue()), selfPos);
		if (candidate == null) {
			nextActionNanos = now + delayNanos();
			return;
		}
		Hand hand = CombatHelper.selectItem(player, SurroundModule.blockFilter(block.getValue()));
		if (hand == null) {
			return;
		}
		if (combat != null && !combat.tryClaimAction(getId())) {
			return;
		}
		CombatHelper.tryPlaceAt(client, player, world, candidate, hand);
		nextActionNanos = now + delayNanos();
	}

	private static BlockPos findHole(ClientWorld world, BlockPos center, int radius, BlockPos selfPos) {
		for (int dx = -radius; dx <= radius; dx++) {
			for (int dz = -radius; dz <= radius; dz++) {
				if (dx * dx + dz * dz > radius * radius) {
					continue;
				}
				for (int dy = -1; dy <= 1; dy++) {
					BlockPos pos = center.add(dx, dy, dz);
					if (pos.equals(selfPos) || pos.equals(selfPos.up()) || isHole(world, pos)) {
						if (isHole(world, pos) && !pos.equals(selfPos) && !pos.equals(selfPos.up())) {
							return pos;
						}
					}
				}
			}
		}
		return null;
	}

	private static boolean isHole(ClientWorld world, BlockPos pos) {
		if (!CombatHelper.isReplaceable(world, pos) || !CombatHelper.isReplaceable(world, pos.up())) {
			return false;
		}
		if (!CombatHelper.isSolid(world, pos.down())) {
			return false;
		}
		for (BlockPos side : SIDES) {
			BlockPos foot = pos.add(side);
			if (!CombatHelper.isSolid(world, foot) || !CombatHelper.isSolid(world, foot.up())) {
				return false;
			}
		}
		return true;
	}

	private long delayNanos() {
		return (long) (delay.getValue() * 1_000_000.0);
	}
}
