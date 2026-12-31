package com.ghostclient.module.player;

import com.ghostclient.keybind.Keybind;
import com.ghostclient.module.Category;
import com.ghostclient.module.Module;
import com.ghostclient.setting.BoolSetting;
import net.minecraft.block.BlockState;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.network.packet.c2s.play.UpdateSelectedSlotC2SPacket;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;

/**
 * Selects the fastest suitable tool in the hotbar while you mine a block.
 * It only changes the selected hotbar slot and keeps the server slot in sync.
 */
public final class AutoToolModule extends Module {
	private final BoolSetting onlyWhileMining = addSetting(
			new BoolSetting("only_while_mining", "Only While Mining", true));
	private final BoolSetting requireSneaking = addSetting(
			new BoolSetting("require_sneaking", "Require Sneaking", false));

	public AutoToolModule() {
		super("auto_tool", "AutoTool", "Selects a suitable tool for the block you are mining.",
				Category.PLAYER, Keybind.NONE);
	}

	@Override
	public void onTick(MinecraftClient client) {
		ClientPlayerEntity player = client.player;
		if (player == null || client.world == null || client.options == null || !player.isAlive()
				|| player.isSpectator()) {
			return;
		}
		if (requireSneaking.getValue() && !player.isSneaking()) {
			return;
		}
		if (onlyWhileMining.getValue() && !client.options.attackKey.isPressed()) {
			return;
		}
		HitResult target = client.crosshairTarget;
		if (!(target instanceof BlockHitResult hit) || target.getType() != HitResult.Type.BLOCK) {
			return;
		}
		BlockState state = client.world.getBlockState(hit.getBlockPos());
		if (state.isAir()) {
			return;
		}
		PlayerInventory inventory = player.getInventory();
		int current = inventory.getSelectedSlot();
		int best = current;
		float bestSpeed = toolScore(inventory.getStack(current), state);
		for (int slot = 0; slot < PlayerInventory.HOTBAR_SIZE; slot++) {
			if (slot == current) {
				continue;
			}
			float speed = toolScore(inventory.getStack(slot), state);
			if (speed > bestSpeed + 0.01F) {
				bestSpeed = speed;
				best = slot;
			}
		}
		if (best != current) {
			inventory.setSelectedSlot(best);
			if (player.networkHandler != null) {
				player.networkHandler.sendPacket(new UpdateSelectedSlotC2SPacket(best));
			}
		}
	}

	private static float toolScore(ItemStack stack, BlockState state) {
		if (stack.isEmpty()) {
			return 0.0F;
		}
		float speed = stack.getMiningSpeedMultiplier(state);
		return stack.isSuitableFor(state) ? speed + 1000.0F : speed;
	}
}
