package com.ghostclient.module.render;

import com.ghostclient.keybind.Keybind;
import com.ghostclient.mixin.SimpleOptionAccessor;
import com.ghostclient.module.Category;
import com.ghostclient.module.CompatStatus;
import com.ghostclient.module.Module;
import com.ghostclient.setting.NumberSetting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.SimpleOption;

/**
 * Lifts the gamma option above its normal maximum so dark areas are fully lit.
 *
 * The game option validator clamps gamma to 0..1, so this module writes the stored
 * option value through a mixin accessor and restores the saved value when turned off.
 * It changes the client display only and sends no packets.
 */
public final class FullbrightModule extends Module {
	private final NumberSetting brightness = addSetting(
			new NumberSetting("brightness", "Brightness", 10.0, 1.0, 15.0, 0.5));

	private boolean saved;
	private Object previousRaw;

	public FullbrightModule() {
		super("fullbright", "Fullbright", "Lights up dark areas by raising the gamma value.",
				Category.RENDER, Keybind.NONE, CompatStatus.UNTESTED);
	}

	@Override
	protected void onEnabled() {
		saved = false;
		previousRaw = null;
	}

	@Override
	protected void onDisabled() {
		restore();
	}

	@Override
	public void onTick(MinecraftClient client) {
		if (client == null || client.options == null) {
			return;
		}
		SimpleOptionAccessor accessor = gammaAccessor(client);
		if (accessor == null) {
			return;
		}
		if (!saved) {
			previousRaw = accessor.ghostclient$getRawValue();
			saved = true;
		}
		double target = brightness.getValue();
		Object current = accessor.ghostclient$getRawValue();
		if (!(current instanceof Double value) || Math.abs(value - target) > 0.0001) {
			accessor.ghostclient$setRawValue(target);
		}
	}

	private void restore() {
		if (!saved) {
			return;
		}
		MinecraftClient client = MinecraftClient.getInstance();
		SimpleOptionAccessor accessor = client == null || client.options == null ? null : gammaAccessor(client);
		if (accessor != null) {
			accessor.ghostclient$setRawValue(previousRaw == null ? 0.5 : previousRaw);
		}
		saved = false;
		previousRaw = null;
	}

	private static SimpleOptionAccessor gammaAccessor(MinecraftClient client) {
		SimpleOption<Double> gamma = client.options.getGamma();
		if (gamma == null) {
			return null;
		}
		return (SimpleOptionAccessor) (Object) gamma;
	}
}
