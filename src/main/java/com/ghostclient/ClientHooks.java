package com.ghostclient;

import com.ghostclient.event.Render2DEvent;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.util.Identifier;

/**
 * Registers every Fabric hook exactly once and forwards them to the client event bus.
 */
public final class ClientHooks {
	private ClientHooks() {
	}

	public static void register(GhostClient ghost) {
		ClientTickEvents.END_CLIENT_TICK.register(ghost::onClientTick);
		ClientPlayConnectionEvents.JOIN.register((handler, sender, client) -> ghost.onConnectionJoin());
		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> ghost.onConnectionDisconnect());

		// Attaching after the last vanilla element inherits the "hide HUD" (F1) condition.
		HudElementRegistry.attachElementAfter(
				VanillaHudElements.SUBTITLES,
				Identifier.of(GhostClient.MOD_ID, "overlay"),
				(context, tickCounter) -> ghost.getEventBus().post(new Render2DEvent(context, tickCounter))
		);

		ClientLifecycleEvents.CLIENT_STOPPING.register(client -> {
			ghost.onClientStopping();
			ghost.getConfigManager().save();
		});
	}
}
