package com.ghostclient.module.combat;

import com.ghostclient.GhostClient;
import com.ghostclient.combat.CombatManager;
import com.ghostclient.keybind.Keybind;
import com.ghostclient.module.Category;
import com.ghostclient.module.Module;
import com.ghostclient.setting.BoolSetting;
import com.ghostclient.setting.NumberSetting;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;

/**
 * Breaks blocks placed around the player (surround blocks) so the player is not trapped.
 * Uses normal block breaking progress, one block at a time.
 */
public final class AntiSurroundModule extends Module {
	private static final BlockPos[] RING = {
			new BlockPos(1, 0, 0), new BlockPos(-1, 0, 0), new BlockPos(0, 0, 1), new BlockPos(0, 0, -1)
	};

	private final NumberSetting range = addSetting(
			new NumberSetting("range", "Range", 3.0, 1.0, 5.0, 0.5));
	private final BoolSetting obsidian = addSetting(
			new BoolSetting("obsidian", "Obsidian", true));
	private final BoolSetting cryingObsidian = addSetting(
			new BoolSetting("crying_obsidian", "Crying Obsidian", true));
	private final BoolSetting enderChest = addSetting(
			new BoolSetting("ender_chest", "Ender Chest", true));
	private final BoolSetting respawnAnchor = addSetting(
			new BoolSetting("respawn_anchor", "Respawn Anchor", true));

	private BlockPos breakingPos;

	public AntiSurroundModule() {
		super("anti_surround", "Anti Surround",
				"Breaks blocks around you so you are not trapped. Use only in private testing worlds.",
				Category.COMBAT, Keybind.NONE);
	}

	@Override
	protected void onDisabled() {
		breakingPos = null;
	}

	@Override
	public void onWorldChange(ClientWorld world) {
		breakingPos = null;
	}

	@Override
	public void onTick(MinecraftClient client) {
		if (!CombatHelper.canAct(client)) {
			return;
		}
		ClientPlayerEntity player = client.player;
		ClientWorld world = client.world;
		double maxRangeSq = range.getValue() * range.getValue();
		BlockPos feet = player.getBlockPos();
		BlockPos best = null;
		double bestSq = maxRangeSq;
		Vec3d center = player.getBoundingBox().getCenter();

		for (int layer = 0; layer < 2; layer++) {
			for (BlockPos offset : RING) {
				BlockPos pos = feet.add(offset.getX(), layer, offset.getZ());
				BlockState state = world.getBlockState(pos);
				if (!shouldBreak(state)) {
					continue;
				}
				double distanceSq = center.squaredDistanceTo(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5);
				if (distanceSq <= bestSq && CombatHelper.canReachBlock(player, pos.toCenterPos())) {
					bestSq = distanceSq;
					best = pos;
				}
			}
		}
		if (best == null) {
			if (breakingPos != null) {
				client.interactionManager.cancelBlockBreaking();
				breakingPos = null;
			}
			return;
		}
		CombatManager combat = GhostClient.get() == null ? null : GhostClient.get().getCombatManager();
		if (combat != null && !combat.tryClaimAction(getId())) {
			return;
		}
		boolean started = !best.equals(breakingPos);
		breakingPos = best;
		Vec3d blockCenter = best.toCenterPos();
		Direction side = Direction.getFacing(center.x - blockCenter.x, center.y - blockCenter.y,
				center.z - blockCenter.z);
		client.interactionManager.updateBlockBreakingProgress(best, side);
		if (started) {
			player.swingHand(Hand.MAIN_HAND);
		}
	}

	private boolean shouldBreak(BlockState state) {
		return (obsidian.getValue() && state.isOf(Blocks.OBSIDIAN))
				|| (cryingObsidian.getValue() && state.isOf(Blocks.CRYING_OBSIDIAN))
				|| (enderChest.getValue() && state.isOf(Blocks.ENDER_CHEST))
				|| (respawnAnchor.getValue() && state.isOf(Blocks.RESPAWN_ANCHOR));
	}
}
