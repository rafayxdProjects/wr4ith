package com.ghostclient.mixin;

import com.ghostclient.GhostClient;
import com.ghostclient.compat.ActionType;
import com.ghostclient.compat.CompatMonitor;
import com.ghostclient.event.AttackEvent;
import com.ghostclient.module.Module;
import com.ghostclient.module.combat.CriticalsModule;
import com.ghostclient.module.combat.HitSelectModule;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.network.ClientPlayerInteractionManager;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.BlockItem;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ClientPlayerInteractionManager.class)
public abstract class ClientPlayerInteractionManagerMixin {
	/**
	 * Every attack (manual click, Triggerbot, Kill Aura, crystal breaking) calls this method.
	 * The event carries the exact entity the client just attacked. Automated module attacks
	 * pass through the compatibility gate first; manual attacks are never changed.
	 */
	@Inject(method = "attackEntity", at = @At("HEAD"), cancellable = true)
	private void ghostclient$onAttack(PlayerEntity player, Entity target, CallbackInfo ci) {
		GhostClient ghost = GhostClient.get();
		if (ghost != null && target != null) {
			// Criticals holds an attack back so the same attack can be sent again during the fall.
			Module criticals = ghost.getModuleManager() == null ? null : ghost.getModuleManager().getById("criticals");
			if (criticals instanceof CriticalsModule critical && critical.delayAttack(player, target)) {
				ci.cancel();
				return;
			}
			// HitSelect only filters direct manual clicks, never automated module attacks.
			if (CompatMonitor.currentModuleId() == null && ghost.getModuleManager() != null) {
				Module hitSelect = ghost.getModuleManager().getById("hit_select");
				if (hitSelect instanceof HitSelectModule select && select.isEnabled()
						&& select.shouldCancelAttack(MinecraftClient.getInstance().player)) {
					ci.cancel();
					return;
				}
			}
			double reach = player == null ? 0.0 : player.distanceTo(target);
			if (!CompatMonitor.allowAction(ActionType.ATTACK, reach)) {
				ci.cancel();
				return;
			}
			ghost.getEventBus().post(new AttackEvent(MinecraftClient.getInstance(), player, target));
		}
	}

	/** Compatibility gate for automated block placement and item use on a block. */
	@Inject(method = "interactBlock", at = @At("HEAD"), cancellable = true)
	private void ghostclient$beforeInteractBlock(ClientPlayerEntity player, Hand hand, BlockHitResult hit,
			CallbackInfoReturnable<ActionResult> cir) {
		if (player == null || hit == null) {
			return;
		}
		boolean placing = player.getStackInHand(hand).getItem() instanceof BlockItem;
		double reach = player.getEyePos().distanceTo(hit.getPos());
		if (!CompatMonitor.allowAction(placing ? ActionType.BLOCK_PLACE : ActionType.ITEM_USE, reach)) {
			cir.setReturnValue(ActionResult.FAIL);
		}
	}

	/** Compatibility gate for automated item use (for example firework rockets). */
	@Inject(method = "interactItem", at = @At("HEAD"), cancellable = true)
	private void ghostclient$beforeInteractItem(PlayerEntity player, Hand hand, CallbackInfoReturnable<ActionResult> cir) {
		if (!CompatMonitor.allowAction(ActionType.ITEM_USE, 0.0)) {
			cir.setReturnValue(ActionResult.FAIL);
		}
	}

	/** Compatibility gate for automated block breaking progress. */
	@Inject(method = "updateBlockBreakingProgress", at = @At("HEAD"), cancellable = true)
	private void ghostclient$beforeBlockBreaking(BlockPos pos, Direction direction,
			CallbackInfoReturnable<Boolean> cir) {
		MinecraftClient client = MinecraftClient.getInstance();
		ClientPlayerEntity player = client == null ? null : client.player;
		double reach = player == null || pos == null ? 0.0 : player.getEyePos().distanceTo(pos.toCenterPos());
		if (!CompatMonitor.allowAction(ActionType.BLOCK_BREAK, reach)) {
			cir.setReturnValue(false);
		}
	}
}
