package com.ghostclient.module.combat;

import com.ghostclient.keybind.Keybind;
import com.ghostclient.module.Category;
import com.ghostclient.module.Module;
import com.ghostclient.setting.BoolSetting;
import com.ghostclient.setting.NumberSetting;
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
 * target with glowstone, then detonates it when it is safe to do so.
 */
public final class AutoAnchorModule extends Module {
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

		BlockPos center = target.getBlockPos();
		for (int dx = -1; dx <= 1; dx++) {
			for (int dz = -1; dz <= 1; dz++) {
				for (int dy = 0; dy <= 1; dy++) {
					BlockPos pos = center.add(dx, dy, dz);
					BlockState state = world.getBlockState(pos);
					if (!state.isOf(Blocks.RESPAWN_ANCHOR)) {
						continue;
					}
					int charges = state.get(RespawnAnchorBlock.CHARGES);
					double distanceSq = player.squaredDistanceTo(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5);
					if (distanceSq > 36.0) {
						continue;
					}
					if (charges == 0 && charge.getValue()) {
						Hand glowstone = CombatHelper.handHolding(player, Items.GLOWSTONE, true);
						if (glowstone != null) {
							BlockHitResult hit = new BlockHitResult(
									new Vec3d(pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5),
									Direction.UP, pos, false);
							if (client.interactionManager.interactBlock(player, glowstone, hit).isAccepted()) {
								player.swingHand(glowstone);
								nextActionNanos = now + delayNanos();
							}
							return;
						}
					} else if (charges > 0 && detonate.getValue()) {
						double safe = safeDistance.getValue();
						if (distanceSq < safe * safe) {
							continue;
						}
						Hand hand = CombatHelper.handNotHolding(player, Items.GLOWSTONE);
						if (hand == null) {
							continue;
						}
						BlockHitResult hit = new BlockHitResult(
								new Vec3d(pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5),
								Direction.UP, pos, false);
						if (client.interactionManager.interactBlock(player, hand, hit).isAccepted()) {
							player.swingHand(hand);
							nextActionNanos = now + delayNanos();
						}
						return;
					}
				}
			}
		}
	}

	private long delayNanos() {
		return (long) (delay.getValue() * 1_000_000.0);
	}
}
