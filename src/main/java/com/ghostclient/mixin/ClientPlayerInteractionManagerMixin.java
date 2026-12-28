package com.ghostclient.mixin;

import com.ghostclient.GhostClient;
import com.ghostclient.event.AttackEvent;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerInteractionManager;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientPlayerInteractionManager.class)
public abstract class ClientPlayerInteractionManagerMixin {
	/**
	 * Every attack (manual click, Triggerbot, Kill Aura, crystal breaking) calls this method.
	 * The event carries the exact entity the client just attacked.
	 */
	@Inject(method = "attackEntity", at = @At("HEAD"))
	private void ghostclient$onAttack(PlayerEntity player, Entity target, CallbackInfo ci) {
		GhostClient ghost = GhostClient.get();
		if (ghost != null && target != null) {
			ghost.getEventBus().post(new AttackEvent(MinecraftClient.getInstance(), player, target));
		}
	}
}
