package com.ghostclient.module.fun;

import com.ghostclient.keybind.Keybind;
import com.ghostclient.module.Category;
import com.ghostclient.module.CompatStatus;
import com.ghostclient.module.Module;
import com.ghostclient.setting.ModeSetting;
import com.ghostclient.setting.NumberSetting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.math.MathHelper;

/** Wobbles or spins the local player's view for fun. Purely a camera rotation. */
public final class DerpModule extends Module {
	private final ModeSetting mode = addSetting(
			new ModeSetting("mode", "Mode", "Wobble", "Wobble", "Spin"));
	private final NumberSetting speed = addSetting(
			new NumberSetting("speed", "Speed", 3.0, 1.0, 10.0, 0.5));

	private float phase;
	private float basePitch;

	public DerpModule() {
		super("derp", "Derp", "Wobbles or spins your view for fun.",
				Category.FUN, Keybind.NONE, CompatStatus.UNTESTED);
	}

	@Override
	protected void onEnabled() {
		phase = 0.0F;
		basePitch = 0.0F;
	}

	@Override
	protected void onDisabled() {
		phase = 0.0F;
	}

	@Override
	public void onWorldChange(ClientWorld world) {
		phase = 0.0F;
	}

	@Override
	public void onTick(MinecraftClient client) {
		ClientPlayerEntity player = client.player;
		if (player == null || client.world == null || !player.isAlive()) {
			return;
		}
		phase += (float) (speed.getValue() * 0.15);
		if ("Spin".equals(mode.getValue())) {
			player.setYaw(player.getYaw() + (float) (speed.getValue() * 6.0));
			return;
		}
		player.setPitch(MathHelper.clamp((float) Math.sin(phase) * 45.0F, -90.0F, 90.0F));
		player.setYaw(player.getYaw() + (float) Math.sin(phase * 0.5) * 1.5F);
	}
}
