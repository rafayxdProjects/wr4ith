package com.ghostclient.event;

import net.minecraft.client.MinecraftClient;

public record TickEvent(MinecraftClient client) {
}
