package com.ghostclient.event;

import net.minecraft.client.world.ClientWorld;

/**
 * Posted when the client world reference changes. The world is null after leaving a server or world.
 */
public record WorldChangeEvent(ClientWorld world) {
}
