package com.ghostclient.module;

import com.ghostclient.GhostClient;
import com.ghostclient.compat.ModuleDiagnostics;
import com.ghostclient.event.AttackEvent;
import com.ghostclient.event.ChatMessageEvent;
import com.ghostclient.event.DisconnectEvent;
import com.ghostclient.event.Render2DEvent;
import com.ghostclient.keybind.Keybind;
import com.ghostclient.notify.Notifier;
import com.ghostclient.setting.Setting;
import com.ghostclient.sound.SoundManager;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.world.ClientWorld;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public abstract class Module {
	private static final Logger LOGGER = LoggerFactory.getLogger("GhostClient/Module");
	private final String id;
	private final String name;
	private final String description;
	private final Category category;
	private final CompatStatus compatStatus;
	private final Keybind keybind;
	private final List<Setting<?>> settings = new ArrayList<>();
	private boolean enabled;
	private boolean expanded;

	protected Module(String id, String name, String description, Category category, int defaultKey) {
		this(id, name, description, category, defaultKey, CompatStatus.UNTESTED);
	}

	protected Module(String id, String name, String description, Category category, int defaultKey,
			CompatStatus compatStatus) {
		this.id = id;
		this.name = name;
		this.description = description;
		this.category = category;
		this.compatStatus = compatStatus == null ? CompatStatus.UNTESTED : compatStatus;
		this.keybind = new Keybind(defaultKey);
	}

	protected <T extends Setting<?>> T addSetting(T setting) {
		settings.add(setting);
		return setting;
	}

	/** Called on the client thread once per tick while enabled. */
	public void onTick(MinecraftClient client) {
	}

	/** Called on the render thread once per frame while enabled. */
	public void onRender2D(Render2DEvent event) {
	}

	/** Called for every module when the world changes, even while disabled. */
	public void onWorldChange(ClientWorld world) {
	}

	/** Called when the local player attacks an entity (manual click or combat module). */
	public void onAttack(AttackEvent event) {
	}

	/** Called for every chat message added to the chat HUD. */
	public void onChatMessage(ChatMessageEvent event) {
	}

	/** Called when the server connection closes. */
	public void onDisconnect(DisconnectEvent event) {
	}

	protected void onEnabled() {
	}

	protected void onDisabled() {
	}

	public String getId() {
		return id;
	}

	public String getName() {
		return name;
	}

	public String getDescription() {
		return description;
	}

	public Category getCategory() {
		return category;
	}

	public CompatStatus getCompatStatus() {
		return compatStatus;
	}

	public Keybind getKeybind() {
		return keybind;
	}

	public List<Setting<?>> getSettings() {
		return Collections.unmodifiableList(settings);
	}

	public boolean isEnabled() {
		return enabled;
	}

	public void setEnabled(boolean enabled) {
		if (this.enabled == enabled) {
			return;
		}
		if (enabled) {
			this.enabled = true;
			try {
				onEnabled();
			} catch (RuntimeException e) {
				// A failed enable must not leave the module marked as running.
				this.enabled = false;
				ModuleDiagnostics.recordFailure(this, "enable", e);
				LOGGER.error("Module '{}' failed during enable and was left off.", name, e);
				return;
			}
			// Combat modules must never run conflicting actions at the same time.
			// This runs only after a successful enable, so a failed enable does not turn others off.
			GhostClient ghost = GhostClient.get();
			if (ghost != null && ghost.getCombatManager() != null) {
				ghost.getCombatManager().disableConflicts(this);
			}
			return;
		}
		this.enabled = false;
		try {
			onDisabled();
		} catch (RuntimeException e) {
			// Keep the module off even when its cleanup fails.
			ModuleDiagnostics.recordFailure(this, "disable", e);
			LOGGER.error("Module '{}' failed during disable; it stays off.", name, e);
		}
	}

	public void toggle() {
		boolean wantEnabled = !enabled;
		setEnabled(wantEnabled);
		// Notify and play sounds only for an actual direct toggle (GUI or keybind), never on config load.
		if (wantEnabled && enabled) {
			Notifier.on(this);
			SoundManager.playToggle(true);
		} else if (!wantEnabled && !enabled) {
			Notifier.off(this);
			SoundManager.playToggle(false);
		}
	}

	/** Restores every setting on this module to its default value. */
	public void resetSettings() {
		for (Setting<?> setting : settings) {
			setting.reset();
		}
	}

	/** GUI-only state: whether the settings panel is open. */
	public boolean isExpanded() {
		return expanded;
	}

	public void setExpanded(boolean expanded) {
		this.expanded = expanded;
	}
}
