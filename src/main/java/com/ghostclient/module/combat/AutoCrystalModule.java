package com.ghostclient.module.combat;

import com.ghostclient.GhostClient;
import com.ghostclient.combat.CombatManager;
import com.ghostclient.compat.CompatMonitor;
import com.ghostclient.keybind.Keybind;
import com.ghostclient.module.Category;
import com.ghostclient.module.Module;
import com.ghostclient.setting.BoolSetting;
import com.ghostclient.setting.NumberSetting;
import net.minecraft.block.Blocks;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.decoration.EndCrystalEntity;
import net.minecraft.item.Items;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;

/**
 * Crystal combat helper for private testing worlds: places End Crystals on obsidian or
 * bedrock next to the combat target, then attacks crystals near the target. Every action
 * is checked against the real block state, entity space and reach before it is sent.
 */
public final class AutoCrystalModule extends Module {
	private static final int SEARCH_RADIUS = 2;

	private final NumberSetting range = addSetting(
			new NumberSetting("range", "Target Range", 4.5, 2.0, 6.0, 0.5));
	private final BoolSetting place = addSetting(
			new BoolSetting("place", "Place Crystals", true));
	private final BoolSetting breakCrystals = addSetting(
			new BoolSetting("break", "Break Crystals", true));
	private final BoolSetting playersOnly = addSetting(
			new BoolSetting("players_only", "Players Only", false));
	private final NumberSetting delay = addSetting(
			new NumberSetting("delay", "Delay (ms)", 100.0, 0.0, 1000.0, 50.0));
	private final NumberSetting safeDistance = addSetting(
			new NumberSetting("safe_distance", "Min Self Distance", 2.5, 0.0, 6.0, 0.5));

	private long nextActionNanos;

	public AutoCrystalModule() {
		super("auto_crystal", "Auto Crystal",
				"Places and breaks End Crystals near a target. Use only in private testing worlds.",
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

		if (breakCrystals.getValue() && breakCrystal(client, player, world, target, combat, now)) {
			return;
		}
		if (!place.getValue()) {
			return;
		}
		placeCrystal(client, player, world, target, combat, now);
	}

	private boolean breakCrystal(MinecraftClient client, ClientPlayerEntity player, ClientWorld world,
			LivingEntity target, CombatManager combat, long now) {
		double targetRangeSq = (range.getValue() + 3.0) * (range.getValue() + 3.0);
		EndCrystalEntity nearest = null;
		double bestSq = Double.MAX_VALUE;
		for (Entity entity : world.getEntities()) {
			if (!(entity instanceof EndCrystalEntity crystal) || crystal.isRemoved()) {
				continue;
			}
			if (!CombatHelper.canReachEntity(player, crystal)) {
				continue;
			}
			double targetSq = crystal.squaredDistanceTo(target);
			if (targetSq > targetRangeSq) {
				continue;
			}
			if (targetSq < bestSq) {
				bestSq = targetSq;
				nearest = crystal;
			}
		}
		if (nearest == null) {
			return false;
		}
		if (combat != null && !combat.tryClaimAction(getId())) {
			return true;
		}
		client.interactionManager.attackEntity(player, nearest);
		player.swingHand(Hand.MAIN_HAND);
		nextActionNanos = now + delayNanos();
		return true;
	}

	private void placeCrystal(MinecraftClient client, ClientPlayerEntity player, ClientWorld world,
			LivingEntity target, CombatManager combat, long now) {
		BlockPos targetPos = target.getBlockPos();
		Vec3d eye = player.getEyePos();
		Vec3d targetCenter = target.getBoundingBox().getCenter();
		BlockPos bestBase = null;
		double bestScore = Double.MAX_VALUE;
		double safe = safeDistance.getValue();

		for (int dx = -SEARCH_RADIUS; dx <= SEARCH_RADIUS; dx++) {
			for (int dz = -SEARCH_RADIUS; dz <= SEARCH_RADIUS; dz++) {
				for (int dy = -1; dy <= 1; dy++) {
					BlockPos base = targetPos.add(dx, dy, dz);
					if (!isCrystalBase(world, base)) {
						continue;
					}
					BlockPos above = base.up();
					if (!world.isAir(above) || !world.isAir(above.up())) {
						continue;
					}
					// Crystal needs a free 1x2x1 box above the base block.
					Box crystalBox = new Box(base.getX(), base.getY() + 1.0, base.getZ(),
							base.getX() + 1.0, base.getY() + 3.0, base.getZ() + 1.0);
					if (!CombatHelper.isBoxFree(world, crystalBox)) {
						continue;
					}
					Vec3d hitPos = new Vec3d(base.getX() + 0.5, base.getY() + 1.0, base.getZ() + 0.5);
					double selfSq = eye.squaredDistanceTo(hitPos);
					if (selfSq < safe * safe || !CombatHelper.canReachBlock(player, hitPos)) {
						continue;
					}
					double score = hitPos.squaredDistanceTo(targetCenter);
					if (score < bestScore) {
						bestScore = score;
						bestBase = base;
					}
				}
			}
		}
		if (bestBase == null) {
			return;
		}
		// Select the crystal only after a valid base was found, so a failed search does not change the hotbar slot.
		Hand hand = CombatHelper.selectItem(player, stack -> stack.isOf(Items.END_CRYSTAL));
		if (hand == null) {
			return;
		}
		if (combat != null && !combat.tryClaimAction(getId())) {
			return;
		}
		Vec3d hitPos = new Vec3d(bestBase.getX() + 0.5, bestBase.getY() + 1.0, bestBase.getZ() + 0.5);
		BlockHitResult hit = new BlockHitResult(hitPos, Direction.UP, bestBase, false);
		if (client.interactionManager.interactBlock(player, hand, hit).isAccepted()) {
			player.swingHand(hand);
			Box crystalBox = new Box(bestBase.getX(), bestBase.getY() + 1.0, bestBase.getZ(),
					bestBase.getX() + 1.0, bestBase.getY() + 2.0, bestBase.getZ() + 1.0);
			CompatMonitor.expectEntity(world, crystalBox, "crystal placement",
					entity -> entity instanceof EndCrystalEntity);
		}
		// Keep the configured pace even when the server rejects the placement.
		nextActionNanos = now + delayNanos();
	}

	private static boolean isCrystalBase(ClientWorld world, BlockPos pos) {
		return world.getBlockState(pos).isOf(Blocks.OBSIDIAN) || world.getBlockState(pos).isOf(Blocks.BEDROCK);
	}

	private long delayNanos() {
		return (long) (delay.getValue() * 1_000_000.0);
	}
}
