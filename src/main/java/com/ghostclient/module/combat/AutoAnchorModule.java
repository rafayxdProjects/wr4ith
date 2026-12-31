package com.ghostclient.module.combat;

import com.ghostclient.GhostClient;
import com.ghostclient.combat.CombatManager;
import com.ghostclient.compat.CompatMonitor;
import com.ghostclient.keybind.Keybind;
import com.ghostclient.module.Category;
import com.ghostclient.module.Module;
import com.ghostclient.setting.BoolSetting;
import com.ghostclient.setting.NumberSetting;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.RespawnAnchorBlock;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.Items;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;

/**
 * Anchor combat helper for private testing worlds: charges a respawn anchor near the
 * combat target with glowstone, then detonates it when the player is at a safe distance.
 */
public final class AutoAnchorModule extends Module {
	private static final int SEARCH_RADIUS = 2;

	private final NumberSetting range = addSetting(
			new NumberSetting("range", "Target Range", 5.0, 2.0, 8.0, 0.5));
	private final BoolSetting charge = addSetting(
			new BoolSetting("charge", "Charge With Glowstone", true));
	private final BoolSetting detonate = addSetting(
			new BoolSetting("detonate", "Detonate Anchors", true));
	private final BoolSetting playersOnly = addSetting(
			new BoolSetting("players_only", "Players Only", false));
	private final NumberSetting delay = addSetting(
			new NumberSetting("delay", "Delay (ms)", 150.0, 0.0, 1000.0, 50.0));
	private final NumberSetting safeDistance = addSetting(
			new NumberSetting("safe_distance", "Min Self Distance", 4.0, 0.0, 10.0, 0.5));

	private long nextActionNanos;

	public AutoAnchorModule() {
		super("auto_anchor", "Auto Anchor",
				"Charges and detonates Respawn Anchors near a target. Use only in private testing worlds.",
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

		List<BlockPos> anchors = findAnchors(world, player, target);
		if (anchors.isEmpty()) {
			return;
		}
		for (BlockPos pos : anchors) {
			BlockState state = world.getBlockState(pos);
			int charges = state.get(RespawnAnchorBlock.CHARGES);
			Vec3d hitPos = new Vec3d(pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5);
			if (!CombatHelper.canReachBlock(player, hitPos)) {
				continue;
			}
			double selfDistanceSq = player.squaredDistanceTo(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5);
			if (charges == 0 && charge.getValue()) {
				Hand glowstone = CombatHelper.selectItem(player, stack -> stack.isOf(Items.GLOWSTONE));
				if (glowstone == null) {
					continue;
				}
				if (combat != null && !combat.tryClaimAction(getId())) {
					return;
				}
				BlockHitResult hit = new BlockHitResult(hitPos, Direction.UP, pos, false);
				if (client.interactionManager.interactBlock(player, glowstone, hit).isAccepted()) {
					player.swingHand(glowstone);
					CompatMonitor.expectBlock(world, pos, blockState -> blockState.isOf(Blocks.RESPAWN_ANCHOR)
							&& blockState.get(RespawnAnchorBlock.CHARGES) > 0, "anchor charge");
				}
				// Keep the configured pace even when the server rejects the charge.
				nextActionNanos = now + delayNanos();
				return;
			}
			if (charges > 0 && detonate.getValue()) {
				double safe = safeDistance.getValue();
				if (selfDistanceSq < safe * safe) {
					continue;
				}
				Hand hand = CombatHelper.handNotHolding(player, Items.GLOWSTONE);
				if (hand == null) {
					continue;
				}
				if (combat != null && !combat.tryClaimAction(getId())) {
					return;
				}
				BlockHitResult hit = new BlockHitResult(hitPos, Direction.UP, pos, false);
				if (client.interactionManager.interactBlock(player, hand, hit).isAccepted()) {
					player.swingHand(hand);
					CompatMonitor.expectBlock(world, pos,
							blockState -> !blockState.isOf(Blocks.RESPAWN_ANCHOR), "anchor detonation");
				}
				// Keep the configured pace even when the server rejects the detonation.
				nextActionNanos = now + delayNanos();
				return;
			}
		}
	}

	/** Anchors within reach of the player, closest to the target first. */
	private List<BlockPos> findAnchors(ClientWorld world, ClientPlayerEntity player, LivingEntity target) {
		BlockPos center = target.getBlockPos();
		List<BlockPos> found = new ArrayList<>();
		for (int dx = -SEARCH_RADIUS; dx <= SEARCH_RADIUS; dx++) {
			for (int dz = -SEARCH_RADIUS; dz <= SEARCH_RADIUS; dz++) {
				for (int dy = -1; dy <= 1; dy++) {
					BlockPos pos = center.add(dx, dy, dz);
					if (!world.getBlockState(pos).isOf(Blocks.RESPAWN_ANCHOR)) {
						continue;
					}
					double distanceSq = player.squaredDistanceTo(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5);
					if (distanceSq > 36.0) {
						continue;
					}
					found.add(pos);
				}
			}
		}
		found.sort(Comparator.comparingDouble(pos -> pos.getSquaredDistance(target.getBlockPos())));
		return found;
	}

	private long delayNanos() {
		return (long) (delay.getValue() * 1_000_000.0);
	}
}
