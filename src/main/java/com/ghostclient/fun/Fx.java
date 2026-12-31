package com.ghostclient.fun;

import net.minecraft.client.MinecraftClient;
import net.minecraft.particle.ParticleEffect;

/**
 * Client-side particle helper for the FUN modules. Particles are created only on this
 * client and are never sent to the server.
 */
public final class Fx {
	private Fx() {
	}

	public static void particle(MinecraftClient client, ParticleEffect effect, double x, double y, double z,
			double vx, double vy, double vz) {
		if (client == null || client.world == null || client.particleManager == null || effect == null) {
			return;
		}
		client.particleManager.addParticle(effect, x, y, z, vx, vy, vz);
	}
}
