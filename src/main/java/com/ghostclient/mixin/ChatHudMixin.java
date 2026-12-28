package com.ghostclient.mixin;

import com.ghostclient.GhostClient;
import com.ghostclient.event.ChatMessageEvent;
import net.minecraft.client.gui.hud.ChatHud;
import net.minecraft.client.gui.hud.MessageIndicator;
import net.minecraft.network.message.MessageSignatureData;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ChatHud.class)
public abstract class ChatHudMixin {
	/**
	 * All chat lines (server chat, system messages) pass through this overload.
	 */
	@Inject(
			method = "addMessage(Lnet/minecraft/text/Text;Lnet/minecraft/network/message/MessageSignatureData;Lnet/minecraft/client/gui/hud/MessageIndicator;)V",
			at = @At("HEAD")
	)
	private void ghostclient$onChatMessage(Text message, MessageSignatureData signature, MessageIndicator indicator,
			CallbackInfo ci) {
		GhostClient ghost = GhostClient.get();
		if (ghost != null && message != null) {
			ghost.getEventBus().post(new ChatMessageEvent(message));
		}
	}
}
