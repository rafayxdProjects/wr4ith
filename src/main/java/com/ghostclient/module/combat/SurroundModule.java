package com.ghostclient.module.combat;

import com.ghostclient.GhostClient;
import com.ghostclient.combat.CombatManager;
import com.ghostclient.keybind.Keybind;
import com.ghostclient.module.Category;
import com.ghostclient.module.Module;
import com.ghostclient.setting.BoolSetting;
import com.ghostclient.setting.ModeSetting;
import com.ghostclient.setting.NumberSetting;
import java.util.function.Predicate;
import net.minecraft.block.Blocks;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;

/**
 * Places obsidian blocks around the player's feet (and head) to protect against crystals
 * and explosions. Places at most one block per delay.
 */
public final class SurroundModule extends Module {
	static final String BLOCK_OBSIDIAN = "Obsidian";
	static final String BLOCK_CRYING = "Crying Obsidian";
	static final String BLOCK_ENDER_CHEST = "Ender Chest";
	private static final BlockPos[] RING = {
			new BlockPos(1, 0, 0), new BlockPos(-1, 0, 0), new BlockPos(0, 0, 1), new BlockPos(0, 0, -1)
	};

	private final ModeSetting block = addSetting(
			new ModeSetting("block", "Block", BLOCK_OBSIDIAN, BLOCK_OBSIDIAN, BLOCK_CRYING, BLOCK_ENDER_CHEST));
	private final BoolSetting headRing = addSetting(
			new BoolSetting("head", "Head Ring", true));
	private final NumberSetting delay = addSetting(
			new NumberSetting("delay", "Delay (ms)", 50.0, 0.0, 500.0, 25.0));

	private long nextActionNanos;

	public SurroundModule() {
		super("surround", "Surround",
				"Places blocks around your feet and head to protect you from explosions.",
				Category.ANARCHY, Keybind.NONE);
	}

	static Predicate<ItemStack> blockFilter(String mode) {
		if (BLOCK_CRYING.equals(mode)) {
			return stack -> stack.isOf(Blocks.CRYING_OBSIDIAN.asItem());
		}
		if (BLOCK_ENDER_CHEST.equals(mode)) {
			return stack -> stack.isOf(Blocks.ENDER_CHEST.asItem());
		}
		return stack -> stack.isOf(Blocks.OBSIDIAN.asItem());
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
		BlockPos feet = player.getBlockPos();
		int layers = headRing.getValue() ? 2 : 1;
		BlockPos target = null;
		search:
		for (int layer = 0; layer < layers; layer++) {
			for (BlockPos offset : RING) {
				BlockPos pos = feet.add(offset.getX(), layer, offset.getZ());
				if (CombatHelper.isReplaceable(world, pos)) {
					target = pos;
					break search;
				}
			}
		}
		if (target == null) {
			// Avoid retrying a blocked placement every tick.
			nextActionNanos = now + (long) (delay.getValue() * 1_000_000.0);
			return;
		}
		Hand hand = CombatHelper.selectItem(player, blockFilter(block.getValue()));
		if (hand == null) {
			return;
		}
		CombatManager combat = GhostClient.get() == null ? null : GhostClient.get().getCombatManager();
		if (combat != null && !combat.tryClaimAction(getId())) {
			return;
		}
		// One placement attempt per delay, so no more than one interact packet is sent.
		CombatHelper.tryPlaceAt(client, player, world, target, hand);
		nextActionNanos = now + (long) (delay.getValue() * 1_000_000.0);
	}
}
