package com.ghostclient.mixin;

import com.ghostclient.compat.CompatMonitor;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayNetworkHandler;
import net.minecraft.network.packet.s2c.play.PlayerPositionLookS2CPacket;
import net.minecraft.network.packet.s2c.play.PlayerRotationS2CPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Read-only observation of server corrections. The packets are never changed or cancelled.
 */
@Mixin(ClientPlayNetworkHandler.class)
public abstract class ClientPlayNetworkHandlerMixin {
	@Inject(method = "onPlayerPositionLook", at = @At("HEAD"))
	private void ghostclient$onPlayerPositionLook(PlayerPositionLookS2CPacket packet, CallbackInfo ci) {
		CompatMonitor.onServerPositionLook(MinecraftClient.getInstance(), packet);
	}

	@Inject(method = "onPlayerRotation", at = @At("HEAD"))
	private void ghostclient$onPlayerRotation(PlayerRotationS2CPacket packet, CallbackInfo ci) {
		CompatMonitor.onServerRotation(MinecraftClient.getInstance(), packet);
	}
}
