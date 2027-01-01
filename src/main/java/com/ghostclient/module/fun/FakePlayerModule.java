package com.ghostclient.module.fun;

import com.ghostclient.keybind.Keybind;
import com.ghostclient.module.Category;
import com.ghostclient.module.CompatStatus;
import com.ghostclient.module.Module;
import com.ghostclient.setting.BoolSetting;
import com.ghostclient.setting.StringSetting;
import com.mojang.authlib.GameProfile;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Set;
import java.util.UUID;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.network.OtherClientPlayerEntity;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.Entity;

/**
 * Spawns one client-side fake player entity near you. It exists only on this client and
 * is never sent to the server. Combat target search ignores it, so it is not attacked as
 * a real player. It uses the same item/skin fallback as other client player entities.
 */
public final class FakePlayerModule extends Module {
	private static final Set<Entity> FAKE_ENTITIES = Collections.newSetFromMap(new IdentityHashMap<>());

	private final StringSetting name = addSetting(
			new StringSetting("name", "Name", "FakePlayer", 16));
	private final BoolSetting follow = addSetting(
			new BoolSetting("follow", "Follow Player", false));
	private final BoolSetting sneak = addSetting(
			new BoolSetting("sneak", "Sneak", false));

	private OtherClientPlayerEntity fake;
	private ClientWorld fakeWorld;

	public FakePlayerModule() {
		super("fake_player", "FakePlayer", "Spawns a fake player that only exists on your client.",
				Category.FUN, Keybind.NONE, CompatStatus.UNTESTED);
	}

	/** True for the fake player entity spawned by this module. */
	public static boolean isFake(Entity entity) {
		return entity != null && FAKE_ENTITIES.contains(entity);
	}

	@Override
	protected void onEnabled() {
		removeFake();
	}

	@Override
	protected void onDisabled() {
		removeFake();
	}

	@Override
	public void onWorldChange(ClientWorld world) {
		removeFake();
	}

	@Override
	public void onTick(MinecraftClient client) {
		ClientPlayerEntity player = client.player;
		ClientWorld world = client.world;
		if (player == null || world == null) {
			removeFake();
			return;
		}
		if (fake != null && (fakeWorld != world || fake.isRemoved())) {
			removeFake();
		}
		if (fake == null) {
			spawn(player, world);
			if (fake == null) {
				return;
			}
		}
		fake.setSneaking(sneak.getValue());
		if (follow.getValue()) {
			double yaw = Math.toRadians(player.getYaw());
			double x = player.getX() - Math.sin(yaw) * 2.0;
			double z = player.getZ() + Math.cos(yaw) * 2.0;
			fake.refreshPositionAndAngles(x, player.getY(), z, player.getYaw(), player.getPitch());
		}
		fake.setHeadYaw(player.getYaw() + 180.0F);
		fake.setBodyYaw(player.getYaw() + 180.0F);
	}

	private void spawn(ClientPlayerEntity player, ClientWorld world) {
		String raw = name.getValue() == null ? "" : name.getValue().trim();
		if (raw.isEmpty()) {
			raw = "FakePlayer";
		}
		if (raw.length() > 16) {
			raw = raw.substring(0, 16);
		}
		UUID uuid = UUID.nameUUIDFromBytes(("FakePlayer:" + raw).getBytes(StandardCharsets.UTF_8));
		OtherClientPlayerEntity entity;
		try {
			entity = new OtherClientPlayerEntity(world, new GameProfile(uuid, raw));
		} catch (RuntimeException e) {
			return;
		}
		double yaw = Math.toRadians(player.getYaw());
		double x = player.getX() - Math.sin(yaw) * 2.0;
		double z = player.getZ() + Math.cos(yaw) * 2.0;
		entity.refreshPositionAndAngles(x, player.getY(), z, player.getYaw() + 180.0F, player.getPitch());
		world.addEntity(entity);
		FAKE_ENTITIES.add(entity);
		fake = entity;
		fakeWorld = world;
	}

	private void removeFake() {
		if (fake != null) {
			FAKE_ENTITIES.remove(fake);
			if (fakeWorld != null && !fake.isRemoved()) {
				fakeWorld.removeEntity(fake.getId(), Entity.RemovalReason.DISCARDED);
			}
		}
		fake = null;
		fakeWorld = null;
	}
}
