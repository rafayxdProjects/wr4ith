package com.ghostclient.module.combat;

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
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;

/**
 * Crystal combat helper for private testing worlds: places End Crystals under a nearby
 * target on obsidian or bedrock, then attacks crystals near the target.
 * It never touches other players' inventories.
 */
public final class AutoCrystalModule extends Module {
	private static final int CRYSTAL_BREAK_RANGE_SQ = 36;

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
		if (player == null || world == null || client.interactionManager == null || client.currentScreen != null) {
			return;
		}
		if (!player.isAlive() || player.isSpectator()) {
			return;
		}
		long now = System.nanoTime();
		if (now < nextActionNanos) {
			return;
		}
		LivingEntity target = CombatHelper.findTarget(player, world, range.getValue(), playersOnly.getValue());
		if (target == null) {
			return;
		}

		if (breakCrystals.getValue()) {
			double targetRangeSq = (range.getValue() + 3.0) * (range.getValue() + 3.0);
			EndCrystalEntity nearest = null;
			double bestSq = Double.MAX_VALUE;
			for (Entity entity : world.getEntities()) {
				if (!(entity instanceof EndCrystalEntity crystal) || crystal.isRemoved()) {
					continue;
				}
				double playerSq = crystal.squaredDistanceTo(player);
				if (playerSq > CRYSTAL_BREAK_RANGE_SQ) {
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
			if (nearest != null) {
				client.interactionManager.attackEntity(player, nearest);
				player.swingHand(Hand.MAIN_HAND);
				nextActionNanos = now + delayNanos();
				return;
			}
		}

		if (!place.getValue()) {
			return;
		}
		Hand hand = CombatHelper.handHolding(player, Items.END_CRYSTAL, true);
		if (hand == null) {
			return;
		}
		BlockPos base = target.getBlockPos().down();
		if (!isCrystalBase(world, base)) {
			return;
		}
		if (!world.getBlockState(base.up()).isAir()) {
			return;
		}
		Vec3d hitCenter = new Vec3d(base.getX() + 0.5, base.getY() + 1.0, base.getZ() + 0.5);
		Vec3d eye = player.getEyePos();
		double selfSq = eye.squaredDistanceTo(hitCenter);
		double safe = safeDistance.getValue();
		if (selfSq < safe * safe || selfSq > 25.0) {
			return;
		}
		BlockHitResult hit = new BlockHitResult(hitCenter, Direction.UP, base, false);
		if (client.interactionManager.interactBlock(player, hand, hit).isAccepted()) {
			player.swingHand(hand);
			nextActionNanos = now + delayNanos();
		}
	}

	private static boolean isCrystalBase(ClientWorld world, BlockPos pos) {
		return world.getBlockState(pos).isOf(Blocks.OBSIDIAN) || world.getBlockState(pos).isOf(Blocks.BEDROCK);
	}

	private long delayNanos() {
		return (long) (delay.getValue() * 1_000_000.0);
	}
}
