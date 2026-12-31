package com.ghostclient.widgets;

import com.ghostclient.GhostClient;
import com.ghostclient.event.AttackEvent;
import com.ghostclient.event.Render2DEvent;
import com.ghostclient.event.TickEvent;
import com.ghostclient.gui.ClickGui;
import com.ghostclient.hud.HudWidget;
import com.ghostclient.keybind.Keybind;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.util.Window;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Owns the widget library, live HUD rendering, the editor keybind and the persistent
 * widget configuration. Independent of modules and the ClickGUI.
 */
public final class WidgetManager {
	private static final Logger LOGGER = LoggerFactory.getLogger("GhostClient/Widgets");
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static final long SAVE_DELAY_MS = 1000L;

	private final GhostClient ghost;
	private final List<Widget> widgets = new ArrayList<>();
	private final Map<String, Widget> byId = new LinkedHashMap<>();
	private final Map<String, Map<String, WidgetConfig.Snapshot>> builtinPresets;
	private final Path path;
	private final Keybind editorKey = new Keybind(WidgetConfig.DEFAULT_EDITOR_KEY);
	private WidgetConfig config = new WidgetConfig();
	private boolean loaded;
	private boolean dirty;
	private long dirtyAt;
	private long lastFrameNanos;
	private final Map<Integer, TrackedKill> trackedKills = new HashMap<>();
	private ClientWorld killWorld;
	private int sessionKills;

	private record TrackedKill(Entity entity, long expiresNanos) {
	}

	public WidgetManager(GhostClient ghost) {
		this.ghost = ghost;
		for (Widget widget : WidgetRegistry.createAll()) {
			widgets.add(widget);
			byId.put(widget.getId(), widget);
		}
		this.builtinPresets = WidgetRegistry.builtinLayouts(widgets);
		this.path = FabricLoader.getInstance().getConfigDir().resolve(GhostClient.MOD_ID).resolve("widgets.json");
	}

	public List<Widget> getWidgets() {
		return Collections.unmodifiableList(widgets);
	}

	public Widget getWidget(String id) {
		return byId.get(id);
	}

	public WidgetConfig getConfig() {
		return config;
	}

	public Keybind getEditorKey() {
		return editorKey;
	}

	public void setEditorKey(int key) {
		config.setEditorKey(key);
		editorKey.setKey(config.getEditorKey());
		markDirty();
	}

	public void markDirty() {
		dirty = true;
		dirtyAt = System.currentTimeMillis();
	}

	public boolean isLoaded() {
		return loaded;
	}

	/** Loads the widget config. On the first start, turns off the old simple HUD widgets. */
	public void load() {
		if (loaded) {
			return;
		}
		loaded = true;
		if (Files.exists(path)) {
			try {
				JsonElement parsed = JsonParser.parseString(Files.readString(path));
				if (!parsed.isJsonObject()) {
					LOGGER.warn("Ignoring widget config {}: root is not an object.", path);
					return;
				}
				config = WidgetConfig.fromJson(parsed.getAsJsonObject());
				for (Widget widget : widgets) {
					WidgetConfig.Snapshot snapshot = config.snapshots().get(widget.getId());
					if (snapshot != null) {
						widget.apply(snapshot);
					} else {
						widget.reset();
					}
				}
				editorKey.setKey(config.getEditorKey());
				dirty = false;
			} catch (Exception e) {
				LOGGER.error("Failed to load widget config from {}", path, e);
			}
			return;
		}
		// First start with the widget system: hide the old HUD widgets so nothing shows twice.
		for (HudWidget legacy : ghost.getHudManager().getWidgets()) {
			legacy.setEnabled(false);
		}
		if (ghost.getConfigManager() != null) {
			ghost.getConfigManager().save();
		}
		saveNow();
	}

	public void onTick(TickEvent event) {
		// Widgets are managed in the Widgets category of the original WR4ITH GUI. There is
		// no separate widget screen, so this tick only saves pending changes.
		editorKey.sync(event.client());
		pollKills(event.client() == null ? null : event.client().world);
		if (dirty && System.currentTimeMillis() - dirtyAt >= SAVE_DELAY_MS) {
			saveNow();
		}
	}

	/** Records attacks by the local player so kill widgets can count deaths. */
	public void onAttack(AttackEvent event) {
		if (event == null || event.client() == null || event.attacker() == null
				|| event.attacker() != event.client().player || event.target() == event.attacker()) {
			return;
		}
		if (!(event.target() instanceof LivingEntity living) || !living.isAlive() || living.isRemoved()) {
			return;
		}
		trackedKills.put(living.getId(), new TrackedKill(living, System.nanoTime() + 3_000_000_000L));
	}

	private void pollKills(ClientWorld world) {
		if (world != killWorld) {
			killWorld = world;
			trackedKills.clear();
		}
		if (trackedKills.isEmpty()) {
			return;
		}
		long now = System.nanoTime();
		Iterator<Map.Entry<Integer, TrackedKill>> iterator = trackedKills.entrySet().iterator();
		while (iterator.hasNext()) {
			TrackedKill tracked = iterator.next().getValue();
			Entity entity = tracked.entity();
			boolean gone = entity == null || world == null || entity.getEntityWorld() != world
					|| entity.isRemoved();
			if (entity instanceof LivingEntity living && living.isDead()) {
				sessionKills++;
				iterator.remove();
			} else if (gone || now > tracked.expiresNanos()) {
				iterator.remove();
			}
		}
	}

	public int getSessionKills() {
		return sessionKills;
	}

	/** Live HUD render, called from the client event bus after the module overlays. */
	public void render(Render2DEvent event) {
		MinecraftClient client = MinecraftClient.getInstance();
		if (client.player == null || client.world == null) {
			return;
		}
		if (client.currentScreen instanceof ClickGui) {
			return;
		}
		if (ghost.getClientSettings() != null && !ghost.getClientSettings().isHudEnabled()) {
			return;
		}
		Window window = client.getWindow();
		int screenWidth = window.getScaledWidth();
		int screenHeight = window.getScaledHeight();
		TextRenderer tr = client.textRenderer;
		DrawContext context = event.context();
		long now = System.nanoTime();
		float dt = lastFrameNanos == 0L ? 0.016F : Math.min(0.05F, (now - lastFrameNanos) / 1_000_000_000.0F);
		lastFrameNanos = now;

		WidgetContext widgetContext = new WidgetContext(client, tr, false, dt, config.isAnimations(),
				WidgetRenderer.accent(config.getAccentIndex()));
		WidgetStyle style = config.getStyle();
		int accent = widgetContext.accent();
		for (Widget widget : widgets) {
			if (!widget.isEnabled()) {
				continue;
			}
			widget.updateAppear(dt, config.isAnimations());
			widget.update(widgetContext);
			if (!widget.isPresent() || widget.getWidth() <= 0 || widget.getHeight() <= 0) {
				continue;
			}
			float scale = widget.getScale();
			int scaledWidth = Math.round(widget.getWidth() * scale);
			int scaledHeight = Math.round(widget.getHeight() * scale);
			int x = (int) Math.round(widget.getX() * Math.max(0, screenWidth - scaledWidth));
			int y = (int) Math.round(widget.getY() * Math.max(0, screenHeight - scaledHeight));
			float alpha = widget.getOpacity() * widget.getAppear();
			context.getMatrices().pushMatrix();
			context.getMatrices().translate(x, y);
			context.getMatrices().scale(scale, scale);
			widget.draw(new WidgetCanvas(context, tr, style, accent, alpha, widget.getBackground()));
			context.getMatrices().popMatrix();
		}
	}

	// ------------------------------------------------------------------ presets and storage

	public List<String> getPresetNames() {
		List<String> names = new ArrayList<>(builtinPresets.keySet());
		for (String name : config.userPresets().keySet()) {
			if (!builtinPresets.containsKey(name)) {
				names.add(name);
			}
		}
		return names;
	}

	public boolean isBuiltinPreset(String name) {
		return builtinPresets.containsKey(name);
	}

	public Map<String, WidgetConfig.Snapshot> getPreset(String name) {
		Map<String, WidgetConfig.Snapshot> builtin = builtinPresets.get(name);
		if (builtin != null) {
			return builtin;
		}
		return config.userPresets().get(name);
	}

	public boolean applyPreset(String name) {
		Map<String, WidgetConfig.Snapshot> preset = getPreset(name);
		if (preset == null) {
			return false;
		}
		for (Widget widget : widgets) {
			WidgetConfig.Snapshot snapshot = preset.get(widget.getId());
			if (snapshot != null) {
				widget.apply(snapshot);
			} else {
				widget.reset();
			}
		}
		markDirty();
		return true;
	}

	public Map<String, WidgetConfig.Snapshot> captureSnapshots() {
		Map<String, WidgetConfig.Snapshot> snapshots = new LinkedHashMap<>();
		for (Widget widget : widgets) {
			snapshots.put(widget.getId(), widget.snapshot());
		}
		return snapshots;
	}

	public boolean saveUserPreset(String name) {
		if (name == null || name.isEmpty() || builtinPresets.containsKey(name)) {
			return false;
		}
		config.userPresets().put(name, captureSnapshots());
		saveNow();
		return true;
	}

	public boolean deleteUserPreset(String name) {
		if (name == null || builtinPresets.containsKey(name)) {
			return false;
		}
		boolean removed = config.userPresets().remove(name) != null;
		if (removed) {
			saveNow();
		}
		return removed;
	}

	public void saveNow() {
		config.snapshots().clear();
		config.snapshots().putAll(captureSnapshots());
		try {
			Path parent = path.getParent();
			if (parent != null) {
				Files.createDirectories(parent);
			}
			Files.writeString(path, GSON.toJson(config.toJson()));
			dirty = false;
		} catch (Exception e) {
			LOGGER.error("Failed to save widget config to {}", path, e);
			dirty = true;
			dirtyAt = System.currentTimeMillis();
		}
	}
}
