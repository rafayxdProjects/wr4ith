package com.ghostclient.module.render;

import com.ghostclient.keybind.Keybind;
import com.ghostclient.module.Category;
import com.ghostclient.module.CompatStatus;
import com.ghostclient.module.Module;
import com.ghostclient.module.fun.FakePlayerModule;
import com.ghostclient.setting.BoolSetting;
import com.ghostclient.setting.NumberSetting;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.Set;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.decoration.ArmorStandEntity;
import net.minecraft.entity.player.PlayerEntity;

/**
 * Highlights nearby entities with the vanilla glow outline, which is visible through
 * walls. The change is local only and is reverted for every entity when the module is
 * turned off or the world changes.
 */
public final class ChamsModule extends Module {
	private final NumberSetting range = addSetting(
			new NumberSetting("range", "Range", 48.0, 8.0, 128.0, 4.0));
	private final BoolSetting playersOnly = addSetting(
			new BoolSetting("players_only", "Players Only", false));

	private final Set<Entity> tagged = Collections.newSetFromMap(new IdentityHashMap<>());

	public ChamsModule() {
		super("chams", "Chams", "Shows entities through walls with a glow outline.",
				Category.RENDER, Keybind.NONE, CompatStatus.UNTESTED);
	}

	@Override
	protected void onEnabled() {
		tagged.clear();
	}

	@Override
	protected void onDisabled() {
		clearGlow();
	}

	@Override
	public void onWorldChange(ClientWorld world) {
		tagged.clear();
	}

	@Override
	public void onTick(MinecraftClient client) {
		ClientWorld world = client.world;
		ClientPlayerEntity player = client.player;
		if (world == null || player == null) {
			clearGlow();
			return;
		}
		double maxSq = range.getValue() * range.getValue();
		for (Iterator<Entity> iterator = tagged.iterator(); iterator.hasNext();) {
			Entity entity = iterator.next();
			if (entity == null || entity.isRemoved() || !entity.isAlive() || entity.getEntityWorld() != world
					|| entity.squaredDistanceTo(player) > maxSq) {
				if (entity != null && entity.isGlowing()) {
					entity.setGlowing(false);
				}
				iterator.remove();
			}
		}
		for (Entity entity : world.getEntities()) {
			if (!(entity instanceof LivingEntity living) || entity == player || !living.isAlive() || living.isRemoved()
					|| living.isSpectator() || living instanceof ArmorStandEntity || FakePlayerModule.isFake(living)) {
				continue;
			}
			if (playersOnly.getValue() && !(living instanceof PlayerEntity)) {
				continue;
			}
			if (living.squaredDistanceTo(player) > maxSq || living.isGlowing()) {
				continue;
			}
			living.setGlowing(true);
			tagged.add(living);
		}
		// Keep the set small and avoid leaking entities that left the world.
		if (tagged.size() > 512) {
			clearGlow();
		}
	}

	private void clearGlow() {
		for (Entity entity : tagged) {
			if (entity != null && entity.isGlowing()) {
				entity.setGlowing(false);
			}
		}
		tagged.clear();
	}
}
