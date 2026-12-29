package com.ghostclient.widgets;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.util.LinkedHashMap;
import java.util.Map;
import org.lwjgl.glfw.GLFW;

/**
 * Persistent widget configuration: global look settings, one saved state per widget and
 * user layout presets. Reads are tolerant: a missing or invalid field keeps its default.
 */
public final class WidgetConfig {
	public static final int DEFAULT_EDITOR_KEY = GLFW.GLFW_KEY_F7;
	public static final int VERSION = 1;

	/** Saved state of one widget. */
	public record Snapshot(boolean enabled, double x, double y, float scale, float opacity, float background) {
		public Snapshot withEnabled(boolean value) {
			return new Snapshot(value, x, y, scale, opacity, background);
		}

		public Snapshot withScale(float value) {
			return new Snapshot(enabled, x, y, value, opacity, background);
		}

		public JsonObject toJson() {
			JsonObject object = new JsonObject();
			object.addProperty("enabled", enabled);
			object.addProperty("x", x);
			object.addProperty("y", y);
			object.addProperty("scale", scale);
			object.addProperty("opacity", opacity);
			object.addProperty("background", background);
			return object;
		}

		/** Returns null when the element is not an object. Missing fields use safe defaults. */
		public static Snapshot fromJson(JsonElement element) {
			if (element == null || !element.isJsonObject()) {
				return null;
			}
			JsonObject object = element.getAsJsonObject();
			boolean enabled = optBoolean(object, "enabled", true);
			double x = optDouble(object, "x", 0.5, 0.0, 1.0);
			double y = optDouble(object, "y", 0.5, 0.0, 1.0);
			float scale = (float) optDouble(object, "scale", 1.0, 0.5, 2.5);
			float opacity = (float) optDouble(object, "opacity", 1.0, 0.10, 1.0);
			float background = (float) optDouble(object, "background", 0.85, 0.0, 1.0);
			return new Snapshot(enabled, x, y, scale, opacity, background);
		}
	}

	private WidgetStyle style = WidgetStyle.GHOST;
	private int accentIndex = 0;
	private boolean snapToGrid = true;
	private boolean animations = true;
	private int editorKey = DEFAULT_EDITOR_KEY;
	private final Map<String, Snapshot> widgets = new LinkedHashMap<>();
	private final Map<String, Map<String, Snapshot>> presets = new LinkedHashMap<>();

	public WidgetStyle getStyle() {
		return style;
	}

	public void setStyle(WidgetStyle style) {
		this.style = style == null ? WidgetStyle.GHOST : style;
	}

	public int getAccentIndex() {
		return accentIndex;
	}

	public void setAccentIndex(int accentIndex) {
		this.accentIndex = Math.floorMod(accentIndex, WidgetRenderer.ACCENT_NAMES.length);
	}

	public boolean isSnapToGrid() {
		return snapToGrid;
	}

	public void setSnapToGrid(boolean snapToGrid) {
		this.snapToGrid = snapToGrid;
	}

	public boolean isAnimations() {
		return animations;
	}

	public void setAnimations(boolean animations) {
		this.animations = animations;
	}

	public int getEditorKey() {
		return editorKey;
	}

	public void setEditorKey(int editorKey) {
		this.editorKey = editorKey > 0 ? editorKey : DEFAULT_EDITOR_KEY;
	}

	public Map<String, Snapshot> snapshots() {
		return widgets;
	}

	public Map<String, Map<String, Snapshot>> userPresets() {
		return presets;
	}

	public JsonObject toJson() {
		JsonObject root = new JsonObject();
		root.addProperty("version", VERSION);
		root.addProperty("style", style.getDisplayName());
		root.addProperty("accent", WidgetRenderer.ACCENT_NAMES[accentIndex]);
		root.addProperty("snap_to_grid", snapToGrid);
		root.addProperty("animations", animations);
		root.addProperty("editor_key", editorKey);

		JsonObject widgetsObject = new JsonObject();
		for (Map.Entry<String, Snapshot> entry : widgets.entrySet()) {
			widgetsObject.add(entry.getKey(), entry.getValue().toJson());
		}
		root.add("widgets", widgetsObject);

		JsonObject presetsObject = new JsonObject();
		for (Map.Entry<String, Map<String, Snapshot>> preset : presets.entrySet()) {
			JsonObject presetObject = new JsonObject();
			for (Map.Entry<String, Snapshot> entry : preset.getValue().entrySet()) {
				presetObject.add(entry.getKey(), entry.getValue().toJson());
			}
			presetsObject.add(preset.getKey(), presetObject);
		}
		root.add("presets", presetsObject);
		return root;
	}

	public static WidgetConfig fromJson(JsonObject root) {
		WidgetConfig config = new WidgetConfig();
		if (root == null) {
			return config;
		}
		config.style = WidgetStyle.fromName(optString(root, "style", "Ghost"));
		config.accentIndex = WidgetRenderer.accentIndex(optString(root, "accent", WidgetRenderer.ACCENT_NAMES[0]));
		config.snapToGrid = optBoolean(root, "snap_to_grid", true);
		config.animations = optBoolean(root, "animations", true);
		int key = (int) optDouble(root, "editor_key", DEFAULT_EDITOR_KEY, 0.0, 100000.0);
		config.editorKey = key > 0 ? key : DEFAULT_EDITOR_KEY;

		JsonElement widgetsElement = root.get("widgets");
		if (widgetsElement != null && widgetsElement.isJsonObject()) {
			for (Map.Entry<String, JsonElement> entry : widgetsElement.getAsJsonObject().entrySet()) {
				Snapshot snapshot = Snapshot.fromJson(entry.getValue());
				if (snapshot != null) {
					config.widgets.put(entry.getKey(), snapshot);
				}
			}
		}

		JsonElement presetsElement = root.get("presets");
		if (presetsElement != null && presetsElement.isJsonObject()) {
			for (Map.Entry<String, JsonElement> preset : presetsElement.getAsJsonObject().entrySet()) {
				if (!preset.getValue().isJsonObject()) {
					continue;
				}
				Map<String, Snapshot> entries = new LinkedHashMap<>();
				for (Map.Entry<String, JsonElement> entry : preset.getValue().getAsJsonObject().entrySet()) {
					Snapshot snapshot = Snapshot.fromJson(entry.getValue());
					if (snapshot != null) {
						entries.put(entry.getKey(), snapshot);
					}
				}
				config.presets.put(preset.getKey(), entries);
			}
		}
		return config;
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
			try {
				return element.getAsBoolean();
			} catch (RuntimeException ignored) {
				return fallback;
			}
		}
		return fallback;
	}

	private static double optDouble(JsonObject object, String key, double fallback, double min, double max) {
		JsonElement element = object.get(key);
		if (element != null && element.isJsonPrimitive() && element.getAsJsonPrimitive().isNumber()) {
			try {
				double value = element.getAsDouble();
				if (!Double.isNaN(value)) {
					return Math.max(min, Math.min(max, value));
				}
			} catch (RuntimeException ignored) {
				return fallback;
			}
		}
		return fallback;
	}
}
