package com.ghostclient.config;

import com.ghostclient.GhostClient;
import com.ghostclient.compat.AcProfile;
import com.ghostclient.compat.CompatMonitor;
import com.ghostclient.friends.FriendManager;
import com.ghostclient.gui.GuiTheme;
import com.ghostclient.hud.HudManager;
import com.ghostclient.hud.HudWidget;
import com.ghostclient.keybind.KeybindManager;
import com.ghostclient.module.Module;
import com.ghostclient.module.ModuleManager;
import com.ghostclient.setting.BoolSetting;
import com.ghostclient.setting.ModeSetting;
import com.ghostclient.setting.NumberSetting;
import com.ghostclient.setting.Setting;
import com.ghostclient.setting.StringSetting;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;
import java.nio.file.Files;
import java.nio.file.Path;
import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Saves and loads the full client state as JSON: modules, keybinds, theme, sounds,
 * notifications, HUD layout and friends. The same JSON is used for config profiles.
 */
public final class ConfigManager {
	private static final Logger LOGGER = LoggerFactory.getLogger("GhostClient/Config");
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

	private final ModuleManager moduleManager;
	private final KeybindManager keybindManager;
	private final ClientSettings clientSettings;
	private final FriendManager friendManager;
	private final HudManager hudManager;
	private final Path path;

	public ConfigManager(ModuleManager moduleManager, KeybindManager keybindManager, ClientSettings clientSettings,
			FriendManager friendManager, HudManager hudManager) {
		this.moduleManager = moduleManager;
		this.keybindManager = keybindManager;
		this.clientSettings = clientSettings;
		this.friendManager = friendManager;
		this.hudManager = hudManager;
		this.path = FabricLoader.getInstance().getConfigDir().resolve(GhostClient.MOD_ID + ".json");
	}

	public void load() {
		if (!Files.exists(path)) {
			return;
		}
		try {
			JsonElement parsed = JsonParser.parseString(Files.readString(path));
			if (!parsed.isJsonObject()) {
				LOGGER.warn("Ignoring config {}: root is not an object.", path);
				return;
			}
			apply(parsed.getAsJsonObject());
		} catch (Exception e) {
			LOGGER.error("Failed to load config from {}", path, e);
		}
	}

	/**
	 * Applies a config object. Missing sections keep their current values, so old
	 * config files still load and new profiles can add fields later.
	 */
	public void apply(JsonObject root) {
		if (root.has("gui_key") && root.get("gui_key").isJsonPrimitive()) {
			keybindManager.getGuiKey().setKey(root.get("gui_key").getAsInt());
		}

		JsonElement settingsElement = root.get("settings");
		if (settingsElement != null && settingsElement.isJsonObject()) {
			applySettings(settingsElement.getAsJsonObject());
		}

		JsonElement friendsElement = root.get("friends");
		if (friendsElement != null && friendsElement.isJsonArray()) {
			friendManager.clear();
			for (JsonElement element : friendsElement.getAsJsonArray()) {
				if (element.isJsonPrimitive() && element.getAsJsonPrimitive().isString()) {
					friendManager.add(element.getAsString());
				}
			}
		}

		JsonElement hudElement = root.get("hud");
		if (hudElement != null && hudElement.isJsonObject()) {
			applyHud(hudElement.getAsJsonObject());
		}

		JsonElement modulesElement = root.get("modules");
		if (modulesElement == null || !modulesElement.isJsonObject()) {
			return;
		}
		JsonObject modulesObject = modulesElement.getAsJsonObject();

		for (Module module : moduleManager.getModules()) {
			JsonElement moduleElement = modulesObject.get(module.getId());
			if (moduleElement == null || !moduleElement.isJsonObject()) {
				continue;
			}
			JsonObject moduleObject = moduleElement.getAsJsonObject();
			if (moduleObject.has("enabled") && moduleObject.get("enabled").isJsonPrimitive()) {
				module.setEnabled(moduleObject.get("enabled").getAsBoolean());
			}
			if (moduleObject.has("key") && moduleObject.get("key").isJsonPrimitive()) {
				module.getKeybind().setKey(moduleObject.get("key").getAsInt());
			}
			JsonElement settingsObjectElement = moduleObject.get("settings");
			if (settingsObjectElement == null || !settingsObjectElement.isJsonObject()) {
				continue;
			}
			JsonObject settingsObject = settingsObjectElement.getAsJsonObject();
			for (Setting<?> setting : module.getSettings()) {
				JsonElement value = settingsObject.get(setting.getId());
				if (value != null && value.isJsonPrimitive()) {
					try {
						applySetting(setting, value.getAsJsonPrimitive());
					} catch (RuntimeException e) {
						LOGGER.warn("Invalid value for {}.{} in config; using default.", module.getId(), setting.getId());
					}
				}
			}
		}
	}

	private void applySettings(JsonObject settings) {
		clientSettings.setTheme(optString(settings, "theme", clientSettings.getTheme()));
		GuiTheme.setTheme(clientSettings.getTheme());
		clientSettings.setGuiAnimations(optBoolean(settings, "gui_animations", clientSettings.isGuiAnimations()));
		clientSettings.setSoundsEnabled(optBoolean(settings, "sounds_enabled", clientSettings.isSoundsEnabled()));
		clientSettings.setSoundPreset(optString(settings, "sound_preset", clientSettings.getSoundPreset()));
		clientSettings.setSoundVolume(optDouble(settings, "sound_volume", clientSettings.getSoundVolume()));
		clientSettings.setNotificationsEnabled(optBoolean(settings, "notifications_enabled", clientSettings.isNotificationsEnabled()));
		clientSettings.setHudEnabled(optBoolean(settings, "hud_enabled", clientSettings.isHudEnabled()));
		clientSettings.setCompatProfile(AcProfile.fromName(
				optString(settings, "compat_profile", clientSettings.getCompatProfile().getDisplayName())));
		CompatMonitor.setProfile(clientSettings.getCompatProfile());
	}

	private void applyHud(JsonObject hud) {
		for (HudWidget widget : hudManager.getWidgets()) {
			JsonElement element = hud.get(widget.getKind().getId());
			if (element == null || !element.isJsonObject()) {
				continue;
			}
			JsonObject object = element.getAsJsonObject();
			if (object.has("enabled") && object.get("enabled").isJsonPrimitive()) {
				try {
					widget.setEnabled(object.get("enabled").getAsBoolean());
				} catch (RuntimeException ignored) {
					// Keep the current visibility.
				}
			}
			if (object.has("x") && object.get("x").isJsonPrimitive()) {
				try {
					widget.setX(object.get("x").getAsDouble());
				} catch (RuntimeException ignored) {
					// Keep the current position.
				}
			}
			if (object.has("y") && object.get("y").isJsonPrimitive()) {
				try {
					widget.setY(object.get("y").getAsDouble());
				} catch (RuntimeException ignored) {
					// Keep the current position.
				}
			}
		}
	}

	private static void applySetting(Setting<?> setting, JsonPrimitive primitive) {
		if (setting instanceof BoolSetting bool) {
			bool.set(primitive.getAsBoolean());
		} else if (setting instanceof NumberSetting number) {
			number.set(primitive.getAsDouble());
		} else if (setting instanceof ModeSetting mode) {
			String value = primitive.getAsString();
			if (mode.getModes().contains(value)) {
				mode.set(value);
			}
		} else if (setting instanceof StringSetting string) {
			string.set(primitive.getAsString());
		}
	}

	private static String optString(JsonObject object, String key, String fallback) {
		JsonElement element = object.get(key);
		if (element != null && element.isJsonPrimitive() && element.getAsJsonPrimitive().isString()) {
			return element.getAsString();
		}
		return fallback;
	}

	private static boolean optBoolean(JsonObject object, String key, boolean fallback) {
		JsonElement element = object.get(key);
		if (element != null && element.isJsonPrimitive() && element.getAsJsonPrimitive().isBoolean()) {
			return element.getAsBoolean();
		}
		return fallback;
	}

	private static double optDouble(JsonObject object, String key, double fallback) {
		JsonElement element = object.get(key);
		if (element != null && element.isJsonPrimitive() && element.getAsJsonPrimitive().isNumber()) {
			return element.getAsDouble();
		}
		return fallback;
	}

	/** Builds the full JSON snapshot used by both the main config and profiles. */
	public JsonObject capture() {
		JsonObject root = new JsonObject();
		root.addProperty("gui_key", keybindManager.getGuiKey().getKey());

		JsonObject settingsObject = new JsonObject();
		settingsObject.addProperty("theme", clientSettings.getTheme());
		settingsObject.addProperty("gui_animations", clientSettings.isGuiAnimations());
		settingsObject.addProperty("sounds_enabled", clientSettings.isSoundsEnabled());
		settingsObject.addProperty("sound_preset", clientSettings.getSoundPreset());
		settingsObject.addProperty("sound_volume", clientSettings.getSoundVolume());
		settingsObject.addProperty("notifications_enabled", clientSettings.isNotificationsEnabled());
		settingsObject.addProperty("hud_enabled", clientSettings.isHudEnabled());
		settingsObject.addProperty("compat_profile", clientSettings.getCompatProfile().getDisplayName());
		root.add("settings", settingsObject);

		JsonArray friendsArray = new JsonArray();
		for (String friend : friendManager.getFriends()) {
			friendsArray.add(friend);
		}
		root.add("friends", friendsArray);

		JsonObject hudObject = new JsonObject();
		for (HudWidget widget : hudManager.getWidgets()) {
			JsonObject widgetObject = new JsonObject();
			widgetObject.addProperty("enabled", widget.isEnabled());
			widgetObject.addProperty("x", widget.getX());
			widgetObject.addProperty("y", widget.getY());
			hudObject.add(widget.getKind().getId(), widgetObject);
		}
		root.add("hud", hudObject);

		JsonObject modulesObject = new JsonObject();
		for (Module module : moduleManager.getModules()) {
			JsonObject moduleObject = new JsonObject();
			moduleObject.addProperty("enabled", module.isEnabled());
			moduleObject.addProperty("key", module.getKeybind().getKey());

			JsonObject moduleSettings = new JsonObject();
			for (Setting<?> setting : module.getSettings()) {
				if (setting instanceof BoolSetting bool) {
					moduleSettings.addProperty(setting.getId(), bool.getValue());
				} else if (setting instanceof NumberSetting number) {
					moduleSettings.addProperty(setting.getId(), number.getValue());
				} else if (setting instanceof ModeSetting mode) {
					moduleSettings.addProperty(setting.getId(), mode.getValue());
				} else if (setting instanceof StringSetting string) {
					moduleSettings.addProperty(setting.getId(), string.getValue());
				}
			}
			moduleObject.add("settings", moduleSettings);
			modulesObject.add(module.getId(), moduleObject);
		}
		root.add("modules", modulesObject);
		return root;
	}

	public void save() {
		try {
			Path parent = path.getParent();
			if (parent != null) {
				Files.createDirectories(parent);
			}
			Files.writeString(path, GSON.toJson(capture()));
		} catch (Exception e) {
			LOGGER.error("Failed to save config to {}", path, e);
		}
	}
}
