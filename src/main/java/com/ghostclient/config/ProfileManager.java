package com.ghostclient.config;

import com.ghostclient.GhostClient;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Named snapshots of the full client configuration, stored as JSON under
 * config/ghostclient/profiles.
 */
public final class ProfileManager {
	private static final Logger LOGGER = LoggerFactory.getLogger("GhostClient/Profiles");
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static final int MAX_NAME_LENGTH = 24;

	private final ConfigManager configManager;
	private final Path directory;
	private String activeProfile;
	private List<String> cachedNames;

	public ProfileManager(ConfigManager configManager) {
		this.configManager = configManager;
		this.directory = FabricLoader.getInstance().getConfigDir()
				.resolve(GhostClient.MOD_ID)
				.resolve("profiles");
	}

	public static String sanitizeName(String raw) {
		if (raw == null) {
			return "";
		}
		StringBuilder builder = new StringBuilder();
		for (int i = 0; i < raw.length() && builder.length() < MAX_NAME_LENGTH; i++) {
			char c = raw.charAt(i);
			if (Character.isLetterOrDigit(c) || c == ' ' || c == '_' || c == '-') {
				builder.append(c);
			}
		}
		return builder.toString().trim();
	}

	public String getActiveProfile() {
		return activeProfile;
	}

	public List<String> list() {
		if (cachedNames == null) {
			cachedNames = loadNames();
		}
		return cachedNames;
	}

	private List<String> loadNames() {
		List<String> names = new ArrayList<>();
		if (!Files.isDirectory(directory)) {
			return names;
		}
		try (DirectoryStream<Path> stream = Files.newDirectoryStream(directory, "*.json")) {
			for (Path file : stream) {
				String fileName = file.getFileName().toString();
				String name = fileName.substring(0, fileName.length() - ".json".length());
				if (!sanitizeName(name).isEmpty()) {
					names.add(name);
				}
			}
		} catch (IOException e) {
			LOGGER.warn("Could not list profiles: {}", e.getMessage());
		}
		names.sort(Comparator.comparing(String::toLowerCase));
		return names;
	}

	public boolean save(String rawName) {
		String name = sanitizeName(rawName);
		if (name.isEmpty()) {
			return false;
		}
		Path file = fileFor(name);
		if (file == null) {
			return false;
		}
		try {
			Files.createDirectories(directory);
			Files.writeString(file, GSON.toJson(configManager.capture()));
			activeProfile = name;
			cachedNames = null;
			return true;
		} catch (Exception e) {
			LOGGER.error("Failed to save profile '{}'", name, e);
			return false;
		}
	}

	public boolean load(String name) {
		Path file = fileFor(name);
		if (file == null || !Files.isRegularFile(file)) {
			return false;
		}
		try {
			JsonElement parsed = JsonParser.parseString(Files.readString(file));
			if (!parsed.isJsonObject()) {
				LOGGER.warn("Ignoring profile '{}': root is not an object.", name);
				return false;
			}
			configManager.apply(parsed.getAsJsonObject());
			activeProfile = name;
			return true;
		} catch (Exception e) {
			LOGGER.error("Failed to load profile '{}'", name, e);
			return false;
		}
	}

	public boolean delete(String name) {
		Path file = fileFor(name);
		if (file == null) {
			return false;
		}
		try {
			boolean removed = Files.deleteIfExists(file);
			if (removed) {
				cachedNames = null;
				if (name.equals(activeProfile)) {
					activeProfile = null;
				}
			}
			return removed;
		} catch (IOException e) {
			LOGGER.warn("Could not delete profile '{}': {}", name, e.getMessage());
			return false;
		}
	}

	/** Returns a file inside the profile folder, or null for an unsafe name. */
	private Path fileFor(String name) {
		if (name == null || name.isEmpty()) {
			return null;
		}
		String sanitized = sanitizeName(name);
		if (!sanitized.equals(name)) {
			return null;
		}
		Path resolved = directory.resolve(name + ".json").normalize();
		if (!resolved.startsWith(directory.normalize())) {
			return null;
		}
		return resolved;
	}
}
