package com.ghostclient.mixin;

import com.ghostclient.GhostClient;
import com.ghostclient.compat.CompatMonitor;
import com.ghostclient.module.Module;
import com.ghostclient.module.misc.ChatSuffixModule;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayNetworkHandler;
import net.minecraft.network.packet.s2c.play.PlayerPositionLookS2CPacket;
import net.minecraft.network.packet.s2c.play.PlayerRotationS2CPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Read-only observation of server corrections. The packets are never changed or cancelled.
 * The only change here is the optional ChatSuffix on your own outgoing chat text.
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

	/** ChatSuffix modifies only the message text you send as a chat message. */
	@ModifyVariable(method = "sendChatMessage", at = @At("HEAD"), argsOnly = true)
	private String ghostclient$chatSuffix(String content) {
		GhostClient ghost = GhostClient.get();
		if (ghost == null || content == null || ghost.getModuleManager() == null) {
			return content;
		}
		Module module = ghost.getModuleManager().getById("chat_suffix");
		if (module instanceof ChatSuffixModule suffix && suffix.isEnabled()) {
			return suffix.applySuffix(content);
		}
		return content;
	}
}
