package com.ghostclient.event;

import net.minecraft.client.MinecraftClient;

/**
 * Posted when the server connection closes. It carries no server data, so a module
 * can only react to the local client state.
 */
public record DisconnectEvent(MinecraftClient client) {
}
