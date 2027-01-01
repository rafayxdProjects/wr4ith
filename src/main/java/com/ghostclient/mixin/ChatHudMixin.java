package com.ghostclient.mixin;

import com.ghostclient.GhostClient;
import com.ghostclient.event.ChatMessageEvent;
import com.ghostclient.module.Module;
import com.ghostclient.module.misc.BetterChatModule;
import com.ghostclient.module.misc.ChatTimestampModule;
import com.ghostclient.module.misc.NameProtectModule;
import net.minecraft.client.gui.hud.ChatHud;
import net.minecraft.client.gui.hud.MessageIndicator;
import net.minecraft.network.message.MessageSignatureData;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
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

	/**
	 * Display-only text changes for ChatTimestamp and NameProtect. The text is only
	 * changed in this client's chat HUD; no packet is touched.
	 */
	@ModifyVariable(
			method = "addMessage(Lnet/minecraft/text/Text;Lnet/minecraft/network/message/MessageSignatureData;Lnet/minecraft/client/gui/hud/MessageIndicator;)V",
			at = @At("HEAD"),
			argsOnly = true
	)
	private Text ghostclient$modifyMessageText(Text message) {
		GhostClient ghost = GhostClient.get();
		if (ghost == null || message == null || ghost.getModuleManager() == null) {
			return message;
		}
		Text result = message;
		Module timestamp = ghost.getModuleManager().getById("chat_timestamp");
		if (timestamp instanceof ChatTimestampModule module) {
			result = module.applyTimestamp(result);
		}
		Module nameProtect = ghost.getModuleManager().getById("name_protect");
		if (nameProtect instanceof NameProtectModule module) {
			result = module.applyProtection(result);
		}
		return result;
	}

	/** BetterChat raises the chat history limit with the configured line count. */
	@ModifyConstant(method = "addMessage(Lnet/minecraft/client/gui/hud/ChatHudLine;)V", constant = @Constant(intValue = 100))
	private int ghostclient$chatHistoryLimit(int original) {
		GhostClient ghost = GhostClient.get();
		if (ghost != null && ghost.getModuleManager() != null) {
			Module module = ghost.getModuleManager().getById("better_chat");
			if (module instanceof BetterChatModule better && better.isEnabled()) {
				return better.getHistoryLimit();
			}
		}
		return original;
	}
}
