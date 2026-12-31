package com.ghostclient.module.fun;

import com.ghostclient.fun.Fx;
import com.ghostclient.keybind.Keybind;
import com.ghostclient.module.Category;
import com.ghostclient.module.Module;
import com.ghostclient.setting.NumberSetting;
import java.util.List;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.decoration.ArmorStandEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.util.math.Box;

/** Shows a client-side dancing particle beat around nearby mobs. */
public final class MobDanceModule extends Module {
	private static final int MAX_MOBS = 6;

	private final NumberSetting radius = addSetting(
			new NumberSetting("radius", "Radius", 10.0, 4.0, 16.0, 1.0));
	private final NumberSetting beat = addSetting(
			new NumberSetting("beat", "Beat (ticks)", 10.0, 4.0, 40.0, 1.0));

	private int ticks;
	private int beatIndex;

	public MobDanceModule() {
		super("mob_dance", "MobDance", "Shows a client-side dancing particle beat around nearby mobs.",
				Category.FUN, Keybind.NONE);
	}

	@Override
	protected void onEnabled() {
		ticks = 0;
		beatIndex = 0;
	}

	@Override
	protected void onDisabled() {
		ticks = 0;
		beatIndex = 0;
	}

	@Override
	public void onWorldChange(net.minecraft.client.world.ClientWorld world) {
		ticks = 0;
		beatIndex = 0;
	}

	@Override
	public void onTick(MinecraftClient client) {
		ClientPlayerEntity player = client.player;
		if (player == null || client.world == null) {
			return;
		}
		int beatTicks = Math.max(1, (int) Math.round(beat.getValue()));
		ticks++;
		if (ticks < beatTicks) {
			return;
		}
		ticks = 0;
		beatIndex++;
		Box box = player.getBoundingBox().expand(radius.getValue());
		List<LivingEntity> mobs = client.world.getEntitiesByClass(LivingEntity.class, box,
				entity -> !(entity instanceof PlayerEntity) && !(entity instanceof ArmorStandEntity)
						&& entity.isAlive() && !entity.isRemoved());
		int shown = 0;
		for (LivingEntity mob : mobs) {
			if (shown >= MAX_MOBS) {
				break;
			}
			shown++;
			double phase = mob.getId() * 1.7 + beatIndex * 0.9;
			double sway = beatIndex % 2 == 0 ? 0.4 : -0.4;
			double x = mob.getX() + Math.cos(phase) * sway;
			double z = mob.getZ() + Math.sin(phase) * sway;
			double y = mob.getBoundingBox().maxY + 0.25 + ((beatIndex + mob.getId()) % 3) * 0.12;
			Fx.particle(client, ParticleTypes.NOTE, x, y, z, 0.0, 0.05, 0.0);
			if ((mob.getId() + beatIndex) % 2 == 0) {
				Fx.particle(client, ParticleTypes.HAPPY_VILLAGER, x, y - 0.15, z, 0.0, 0.0, 0.0);
			}
		}
	}
}
