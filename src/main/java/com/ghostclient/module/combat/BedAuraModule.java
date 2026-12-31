package com.ghostclient.module.combat;

import com.ghostclient.GhostClient;
import com.ghostclient.combat.CombatManager;
import com.ghostclient.compat.CompatMonitor;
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
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

/**
 * Bed combat helper for private testing worlds in the Nether and the End: places a bed
 * next to the target and uses it to explode. Beds only explode in those dimensions, so
 * the module stays idle in the Overworld.
 */
public final class BedAuraModule extends Module {
	private static final int SEARCH_RADIUS = 2;

	private final NumberSetting range = addSetting(
			new NumberSetting("range", "Target Range", 5.5, 2.0, 8.0, 0.5));
	private final BoolSetting playersOnly = addSetting(
			new BoolSetting("players_only", "Players Only", false));
	private final NumberSetting delay = addSetting(
			new NumberSetting("delay", "Delay (ms)", 200.0, 0.0, 1000.0, 50.0));
	private final NumberSetting safeDistance = addSetting(
			new NumberSetting("safe_distance", "Min Self Distance", 8.0, 4.0, 16.0, 0.5));

	private long nextActionNanos;

	public BedAuraModule() {
		super("bed_aura", "Bed Aura",
				"Places and explodes beds near a target in the Nether or the End. Private testing only.",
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
		ClientPlayerEntity player = client.player;
		ClientWorld world = client.world;
		if (!CombatHelper.canAct(client)) {
			return;
		}
		if (!isExplodingDimension(world)) {
			return;
		}
		long now = System.nanoTime();
		if (now < nextActionNanos) {
			return;
		}
		CombatManager combat = GhostClient.get() == null ? null : GhostClient.get().getCombatManager();
		LivingEntity target = combat != null
				? combat.getTargetFor(this, player, world, range.getValue(), playersOnly.getValue())
				: CombatHelper.findTarget(player, world, range.getValue(), playersOnly.getValue());
		if (target == null) {
			return;
		}
		if (explodeBed(client, player, world, target, combat, now)) {
			return;
		}
		placeBed(client, player, world, target, combat, now);
	}

	private static boolean isExplodingDimension(ClientWorld world) {
		return world.getRegistryKey() == World.NETHER || world.getRegistryKey() == World.END;
	}

	private boolean explodeBed(MinecraftClient client, ClientPlayerEntity player, ClientWorld world,
			LivingEntity target, CombatManager combat, long now) {
		BlockPos center = target.getBlockPos();
		BlockPos bedPos = null;
		double bestSq = Double.MAX_VALUE;
		for (int dx = -SEARCH_RADIUS; dx <= SEARCH_RADIUS; dx++) {
			for (int dz = -SEARCH_RADIUS; dz <= SEARCH_RADIUS; dz++) {
				for (int dy = -1; dy <= 1; dy++) {
					BlockPos pos = center.add(dx, dy, dz);
					BlockState state = world.getBlockState(pos);
					if (!state.isIn(net.minecraft.registry.tag.BlockTags.BEDS)) {
						continue;
					}
					Vec3d hitPos = pos.toCenterPos();
					if (!CombatHelper.canReachBlock(player, hitPos)) {
						continue;
					}
					double selfSq = player.squaredDistanceTo(hitPos);
					double safe = safeDistance.getValue();
					if (selfSq < safe * safe) {
						continue;
					}
					double score = hitPos.squaredDistanceTo(target.getBoundingBox().getCenter());
					if (score < bestSq) {
						bestSq = score;
						bedPos = pos;
					}
				}
			}
		}
		if (bedPos == null) {
			return false;
		}
		Hand hand = CombatHelper.handNotMatching(player, stack -> stack.isIn(ItemTags.BEDS));
		if (hand == null) {
			return false;
		}
		if (combat != null && !combat.tryClaimAction(getId())) {
			return true;
		}
		BlockPos pos = bedPos;
		Vec3d hitPos = pos.toCenterPos();
		BlockHitResult hit = new BlockHitResult(hitPos, Direction.UP, pos, false);
		if (client.interactionManager.interactBlock(player, hand, hit).isAccepted()) {
			player.swingHand(hand);
		}
		// Keep the configured pace even when the server rejects the detonation.
		nextActionNanos = now + delayNanos();
		return true;
	}

	private void placeBed(MinecraftClient client, ClientPlayerEntity player, ClientWorld world,
			LivingEntity target, CombatManager combat, long now) {
		Direction facing = player.getHorizontalFacing();
		BlockPos targetPos = target.getBlockPos();
		double safe = safeDistance.getValue();
		BlockPos bestFoot = null;
		double bestScore = Double.MAX_VALUE;

		for (int dx = -SEARCH_RADIUS; dx <= SEARCH_RADIUS; dx++) {
			for (int dz = -SEARCH_RADIUS; dz <= SEARCH_RADIUS; dz++) {
				for (int dy = -1; dy <= 0; dy++) {
					BlockPos foot = targetPos.add(dx, dy, dz);
					BlockPos head = foot.offset(facing);
					if (foot.equals(targetPos) || head.equals(targetPos)) {
						continue;
					}
					if (!CombatHelper.isReplaceable(world, foot) || !CombatHelper.isReplaceable(world, head)) {
						continue;
					}
					BlockPos support = foot.down();
					BlockPos headSupport = head.down();
					if (!supportsBed(world, support) || !supportsBed(world, headSupport)) {
						continue;
					}
					Box bedBox = new Box(Math.min(foot.getX(), head.getX()), foot.getY(),
							Math.min(foot.getZ(), head.getZ()), Math.max(foot.getX(), head.getX()) + 1.0,
							foot.getY() + 0.56, Math.max(foot.getZ(), head.getZ()) + 1.0);
					if (!CombatHelper.isBoxFree(world, bedBox)) {
						continue;
					}
					Vec3d hitPos = new Vec3d(foot.getX() + 0.5, foot.getY(), foot.getZ() + 0.5);
					if (!CombatHelper.canReachBlock(player, hitPos)) {
						continue;
					}
					if (player.squaredDistanceTo(foot.getX() + 0.5, foot.getY() + 0.5, foot.getZ() + 0.5)
							< safe * safe) {
						continue;
					}
					double score = hitPos.squaredDistanceTo(target.getBoundingBox().getCenter());
					if (score < bestScore) {
						bestScore = score;
						bestFoot = foot;
					}
				}
			}
		}
		if (bestFoot == null) {
			return;
		}
		// Select the bed only after a valid placement spot was found.
		Hand hand = CombatHelper.selectItem(player, stack -> stack.isIn(ItemTags.BEDS));
		if (hand == null) {
			return;
		}
		if (combat != null && !combat.tryClaimAction(getId())) {
			return;
		}
		BlockPos support = bestFoot.down();
		Vec3d hitPos = new Vec3d(bestFoot.getX() + 0.5, bestFoot.getY(), bestFoot.getZ() + 0.5);
		BlockHitResult hit = new BlockHitResult(hitPos, Direction.UP, support, false);
		ItemStack held = player.getStackInHand(hand);
		if (client.interactionManager.interactBlock(player, hand, hit).isAccepted()) {
			player.swingHand(hand);
			CompatMonitor.expectPlacedBlock(world, bestFoot, held, "bed placement");
		}
		// Keep the configured pace even when the server rejects the placement.
		nextActionNanos = now + delayNanos();
	}

	private static boolean supportsBed(ClientWorld world, BlockPos pos) {
		BlockState state = world.getBlockState(pos);
		return !state.isOf(Blocks.AIR) && state.isSideSolidFullSquare(world, pos, Direction.UP);
	}

	private long delayNanos() {
		return (long) (delay.getValue() * 1_000_000.0);
	}
}
