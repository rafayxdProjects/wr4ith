package com.ghostclient.module.fun;

import com.ghostclient.keybind.Keybind;
import com.ghostclient.module.Category;
import com.ghostclient.module.CompatStatus;
import com.ghostclient.module.Module;
import com.ghostclient.setting.StringSetting;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.util.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Shows a custom cape on your player. It reads a 64x32 PNG cape image from the configured
 * file, or uses a simple built-in cape when the file is missing or not valid. The cape is
 * shown only on this client through the skin hook and sends no packets.
 */
public final class CustomCapeModule extends Module {
	private static final Logger LOGGER = LoggerFactory.getLogger("GhostClient/CustomCape");
	private static final Identifier CAPE_ID = Identifier.of("wr4ith", "custom_cape");

	private final StringSetting file = addSetting(
			new StringSetting("file", "Cape PNG", "config/wr4ith-cape.png", 160));

	private Identifier activeTexture;
	private NativeImageBackedTexture texture;
	private boolean loaded;

	public CustomCapeModule() {
		super("custom_cape", "CustomCape", "Shows a custom cape on your player, loaded from a PNG file.",
				Category.FUN, Keybind.NONE, CompatStatus.UNTESTED);
	}

	/** Cape texture to use, or null when the module is off or the cape is not ready. */
	public Identifier capeTexture() {
		return isEnabled() ? activeTexture : null;
	}

	@Override
	protected void onEnabled() {
		loaded = false;
		activeTexture = null;
	}

	@Override
	protected void onDisabled() {
		loaded = false;
		activeTexture = null;
	}

	@Override
	public void onTick(MinecraftClient client) {
		if (loaded || client == null || client.getTextureManager() == null) {
			return;
		}
		loadCape(client);
	}

	private void loadCape(MinecraftClient client) {
		loaded = true;
		String configured = file.getValue() == null ? "" : file.getValue().trim();
		NativeImage image = null;
		if (!configured.isEmpty()) {
			try {
				Path path = FabricLoader.getInstance().getGameDir().resolve(configured);
				if (Files.isRegularFile(path)) {
					try (InputStream in = Files.newInputStream(path)) {
						image = NativeImage.read(in);
					}
				}
			} catch (IOException | RuntimeException e) {
				LOGGER.warn("Could not read cape image '{}': {}", configured, e.getMessage());
				image = null;
			}
		}
		if (image != null && (image.getWidth() != 64 || image.getHeight() != 32)) {
			LOGGER.warn("Cape image must be 64x32 pixels, got {}x{}. Using the built-in cape.",
					image.getWidth(), image.getHeight());
			image.close();
			image = null;
		}
		if (image == null) {
			image = createDefaultCape();
		}
		try {
			NativeImageBackedTexture newTexture = new NativeImageBackedTexture(() -> "wr4ith custom cape", image);
			client.getTextureManager().registerTexture(CAPE_ID, newTexture);
			texture = newTexture;
			activeTexture = CAPE_ID;
		} catch (RuntimeException e) {
			image.close();
			LOGGER.warn("Could not register the custom cape texture: {}", e.getMessage());
		}
	}

	/** 64x32 fallback cape with a dark blue to purple gradient and a white center stripe. */
	private static NativeImage createDefaultCape() {
		NativeImage image = new NativeImage(64, 32, true);
		for (int y = 0; y < 16; y++) {
			for (int x = 0; x < 10; x++) {
				int red = 34 + x * 10;
				int green = 24 + y * 4;
				int blue = 96 + y * 8;
				int color = 0xFF000000 | (red << 16) | (green << 8) | blue;
				if (x >= 4 && x <= 5) {
					color = 0xFFF2F4F8;
				} else if (x == 0 || x == 9) {
					color = 0xFF7A4DFF;
				}
				image.setColorArgb(x, y, color);
			}
		}
		return image;
	}
}
