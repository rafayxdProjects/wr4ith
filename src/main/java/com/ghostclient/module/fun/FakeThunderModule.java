package com.ghostclient.module.fun;

import com.ghostclient.fun.Fx;
import com.ghostclient.keybind.Keybind;
import com.ghostclient.module.Category;
import com.ghostclient.module.Module;
import com.ghostclient.setting.BoolSetting;
import com.ghostclient.setting.NumberSetting;
import java.util.Random;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LightningEntity;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;

/**
 * Creates client-side lightning and thunder around the player at a set interval.
 * The lightning is a local entity and the sound is played on this client only.
 */
public final class FakeThunderModule extends Module {
	private final NumberSetting interval = addSetting(
			new NumberSetting("interval", "Interval (s)", 6.0, 1.5, 30.0, 0.5));
	private final NumberSetting distance = addSetting(
			new NumberSetting("distance", "Distance", 10.0, 3.0, 30.0, 1.0));
	private final BoolSetting sound = addSetting(
			new BoolSetting("sound", "Thunder Sound", true));

	private final Random random = new Random();
	private long nextAtMs;

	public FakeThunderModule() {
		super("fake_thunder", "FakeThunder", "Creates client-side lightning and thunder around you.",
				Category.FUN, Keybind.NONE);
	}

	@Override
	protected void onEnabled() {
		nextAtMs = System.currentTimeMillis() + 500L;
	}

	@Override
	protected void onDisabled() {
		nextAtMs = 0L;
	}

	@Override
	public void onTick(MinecraftClient client) {
		ClientPlayerEntity player = client.player;
		if (player == null || client.world == null) {
			return;
		}
		long now = System.currentTimeMillis();
		if (now < nextAtMs) {
			return;
		}
		double jitter = 1.0 + random.nextDouble() * 0.4;
		nextAtMs = now + (long) (interval.getValue() * jitter * 1000.0);
		double angle = random.nextDouble() * Math.PI * 2.0;
		double dist = distance.getValue() * (0.5 + random.nextDouble() * 0.5);
		double x = player.getX() + Math.cos(angle) * dist;
		double z = player.getZ() + Math.sin(angle) * dist;
		double y = player.getY();
		boolean spawned = false;
		try {
			LightningEntity bolt = new LightningEntity(EntityType.LIGHTNING_BOLT, client.world);
			bolt.refreshPositionAfterTeleport(x, y, z);
			bolt.setCosmetic(true);
			client.world.addEntity(bolt);
			spawned = true;
		} catch (RuntimeException e) {
			spawned = false;
		}
		if (!spawned) {
			// Visual fallback when a local lightning entity cannot be added.
			for (int i = 0; i < 24; i++) {
				double progress = i / 23.0;
				Fx.particle(client, ParticleTypes.END_ROD,
						x + Math.sin(i * 1.3) * 0.5, y + progress * 12.0, z + Math.cos(i * 1.1) * 0.5,
						0.0, 0.0, 0.0);
			}
		}
		if (sound.getValue()) {
			client.world.playSoundClient(x, y, z, SoundEvents.ENTITY_LIGHTNING_BOLT_THUNDER,
					SoundCategory.WEATHER, 1.0F, 1.0F, false);
		}
	}
}
