package com.ghostclient.mixin;

import com.ghostclient.module.misc.PacketLoggerModule;
import io.netty.channel.ChannelHandlerContext;
import net.minecraft.network.ClientConnection;
import net.minecraft.network.packet.Packet;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Read-only packet observation for the PacketLogger module. Packets are never changed. */
@Mixin(ClientConnection.class)
public abstract class ClientConnectionMixin {
	@Inject(method = "send(Lnet/minecraft/network/packet/Packet;)V", at = @At("HEAD"))
	private void ghostclient$logOutgoing(Packet<?> packet, CallbackInfo ci) {
		PacketLoggerModule.log("C2S", packet);
	}

	@Inject(method = "channelRead0", at = @At("HEAD"))
	private void ghostclient$logIncoming(ChannelHandlerContext context, Packet<?> packet, CallbackInfo ci) {
		PacketLoggerModule.log("S2C", packet);
	}
}
